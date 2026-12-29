
package com.trekverse.service;

import java.util.Comparator;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;

@Service
public class PdfReportService {

    private final StudentAnalyticsService analyticsService;
    private final EarlyWarningService earlyWarningService;
    private final JdbcTemplate jdbcTemplate;

    private static final Color NAVY = new Color(23, 52, 95);
    private static final Color BLUE = new Color(42, 103, 180);
    private static final Color LIGHT_BLUE = new Color(235, 242, 251);
    private static final Color LIGHT_GREY = new Color(245, 247, 250);
    private static final Color DARK_GREY = new Color(85, 95, 110);

    public PdfReportService(
            StudentAnalyticsService analyticsService,
            EarlyWarningService earlyWarningService,
            JdbcTemplate jdbcTemplate) {

        this.analyticsService = analyticsService;
        this.earlyWarningService = earlyWarningService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public byte[] generateStudentReport(Long studentId) {

        Map<String, Object> analytics =
                analyticsService.getStudentAnalytics(studentId);

        Map<String, Object> warning =
                earlyWarningService.evaluateStudent(studentId);

        String studentSql =
                "SELECT s.student_id AS studentId, " +
                "s.roll_number AS rollNumber, " +
                "s.current_semester AS currentSemester, " +
                "s.admission_year AS admissionYear, " +
                "u.full_name AS studentName, " +
                "u.email AS email, " +
                "d.department_name AS departmentName, " +
                "d.department_code AS departmentCode " +
                "FROM students s " +
                "JOIN users u ON s.user_id = u.user_id " +
                "LEFT JOIN departments d ON s.department_id = d.department_id " +
                "WHERE s.student_id = ?";

        List<Map<String, Object>> studentRows =
                jdbcTemplate.queryForList(studentSql, studentId);

        if (studentRows.isEmpty()) {
            throw new RuntimeException(
                    "Student not found with ID: " + studentId);
        }

        Map<String, Object> student = studentRows.get(0);

        List<Map<String, Object>> semesterRows =
                loadSemesterRows(studentId);

        Map<String, Object> dataPeriod =
                loadDataPeriod(studentId);

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        Document document =
                new Document(PageSize.A4, 40, 40, 45, 45);

        try {

            PdfWriter writer =
                    PdfWriter.getInstance(document, output);

            writer.setPageEvent(new FooterEvent());

            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 25, NAVY);

            Font subtitleFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 11, DARK_GREY);

            Font sectionFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 12, Color.WHITE);

            Font normalFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 10, Color.BLACK);

            Font boldFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 10, NAVY);

            Font smallFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 9, DARK_GREY);

            // REPORT HEADER

            addCentered(document, "TREKVERSE", titleFont, 5);

            addCentered(
                    document,
                    "ACADEMIC PERFORMANCE MONITORING REPORT",
                    subtitleFont,
                    5);

            addCentered(
                    document,
                    "Generated on: " + LocalDate.now(),
                    smallFont,
                    4);

            document.add(new Paragraph(
                    "Data period: "
                    + value(dataPeriod, "fromDate")
                    + " to "
                    + value(dataPeriod, "toDate"),
                    smallFont));

            document.add(new Paragraph(" "));

            // 1. STUDENT INFORMATION

            addSection(
                    document,
                    "1. STUDENT INFORMATION",
                    sectionFont);

            PdfPTable studentTable = new PdfPTable(2);

            studentTable.setWidthPercentage(100);
            studentTable.setWidths(new float[]{1.2f, 2f});
            studentTable.setSpacingAfter(12);

            addDetail(studentTable, "Student Name",
                    student.get("studentName"), boldFont, normalFont);

            addDetail(studentTable, "Student ID",
                    student.get("studentId"), boldFont, normalFont);

            addDetail(studentTable, "Roll Number",
                    student.get("rollNumber"), boldFont, normalFont);

            addDetail(studentTable, "Email",
                    student.get("email"), boldFont, normalFont);

            addDetail(studentTable, "Department",
                    student.get("departmentName"), boldFont, normalFont);

            addDetail(studentTable, "Department Code",
                    student.get("departmentCode"), boldFont, normalFont);

            addDetail(studentTable, "Admission Year",
                    student.get("admissionYear"), boldFont, normalFont);

            addDetail(studentTable, "Current Semester",
                    student.get("currentSemester"), boldFont, normalFont);

            if (!semesterRows.isEmpty()) {

                Map<String, Object> latest =
                        semesterRows.get(semesterRows.size() - 1);

                addDetail(studentTable, "Latest Academic Year",
                        latest.get("academicYear"),
                        boldFont, normalFont);
            }

            document.add(studentTable);

            // 2. OVERALL PERFORMANCE

            addSection(
                    document,
                    "2. OVERALL ACADEMIC PERFORMANCE",
                    sectionFont);

            PdfPTable summary = new PdfPTable(3);

            summary.setWidthPercentage(100);
            summary.setSpacingAfter(10);

            addSummaryCard(
                    summary,
                    "TOTAL SUBJECTS",
                    value(analytics, "totalSubjects"),
                    normalFont,
                    boldFont);

            addSummaryCard(
                    summary,
                    "ATTENDANCE",
                    percent(analytics.get("attendancePercentage")),
                    normalFont,
                    boldFont);

            addSummaryCard(
                    summary,
                    "AVERAGE MARKS",
                    percent(analytics.get("marksPercentage")),
                    normalFont,
                    boldFont);

            document.add(summary);

            PdfPTable marksSummary = new PdfPTable(2);

            marksSummary.setWidthPercentage(100);

            addDetail(marksSummary, "Marks Obtained",
                    analytics.get("totalMarksObtained"),
                    boldFont, normalFont);

            addDetail(marksSummary, "Maximum Marks",
                    analytics.get("totalMaximumMarks"),
                    boldFont, normalFont);

            addDetail(marksSummary, "CGPA",
                    "Not available - CGPA data is not currently stored",
                    boldFont, normalFont);

            document.add(marksSummary);

            document.add(new Paragraph(" "));

            // 3. ATTENDANCE SUMMARY

            addSection(
                    document,
                    "3. ATTENDANCE SUMMARY",
                    sectionFont);

            PdfPTable attendance = new PdfPTable(2);

            attendance.setWidthPercentage(100);
            attendance.setSpacingAfter(10);

            addDetail(attendance, "Attendance Percentage",
                    percent(analytics.get("attendancePercentage")),
                    boldFont, normalFont);

            addDetail(attendance, "Present Days",
                    analytics.get("presentDays"),
                    boldFont, normalFont);

            addDetail(attendance, "Absent Days",
                    analytics.get("absentDays"),
                    boldFont, normalFont);

            addDetail(attendance, "Leave Days",
                    analytics.get("leaveDays"),
                    boldFont, normalFont);

            document.add(attendance);

            // 4. SUBJECT-WISE PERFORMANCE

            addSection(
                    document,
                    "4. SUBJECT-WISE PERFORMANCE",
                    sectionFont);

            List<Map<String, Object>> subjects =
                    extractSubjectRows(
                            analytics.get("subjectPerformance"));

            if (subjects.isEmpty()) {

                document.add(new Paragraph(
                        "Subject performance details are not available.",
                        normalFont));

            } else {

                PdfPTable subjectTable = new PdfPTable(5);

                subjectTable.setWidthPercentage(100);

                subjectTable.setWidths(
                        new float[]{2.2f, 1.2f, 1.1f, 1.1f, 1.2f});

                addTableHeader(subjectTable, "Subject");
                addTableHeader(subjectTable, "Attendance");
                addTableHeader(subjectTable, "Marks %");
                addTableHeader(subjectTable, "Obtained");
                addTableHeader(subjectTable, "Maximum");

                for (Map<String, Object> subject : subjects) {

                    addTableCell(
                            subjectTable,
                            value(subject, "subjectName"),
                            normalFont);

                    addTableCell(
                            subjectTable,
                            percent(subject.get("attendancePercentage")),
                            normalFont);

                    addTableCell(
                            subjectTable,
                            percent(subject.get("marksPercentage")),
                            normalFont);

                    addTableCell(
                            subjectTable,
                            value(subject, "marksObtained"),
                            normalFont);

                    addTableCell(
                            subjectTable,
                            value(subject, "maximumMarks"),
                            normalFont);
                }

                document.add(subjectTable);


                // 5. SUBJECT COMPARISON
                document.add(new Paragraph(" "));
                addSection(document, "5. SUBJECT COMPARISON", sectionFont);

                List<Map<String, Object>> comparableSubjects = subjects.stream()
                        .filter(s -> hasRecordedMarks(s))
                        .toList();

                if (comparableSubjects.size() >= 2) {

                    Map<String, Object> highest = comparableSubjects.stream()
                            .max(Comparator.comparingDouble(
                                    s -> number(s.get("marksPercentage"))))
                            .orElse(null);

                    Map<String, Object> lowest = comparableSubjects.stream()
                            .min(Comparator.comparingDouble(
                                    s -> number(s.get("marksPercentage"))))
                            .orElse(null);

                    document.add(new Paragraph(
                            "Highest recorded subject result: "
                            + value(highest, "subjectName")
                            + " ("
                            + percent(highest.get("marksPercentage"))
                            + ").",
                            normalFont));

                    document.add(new Paragraph(
                            "Lowest recorded subject result: "
                            + value(lowest, "subjectName")
                            + " ("
                            + percent(lowest.get("marksPercentage"))
                            + ").",
                            normalFont));

                    document.add(new Paragraph(
                            "These are relative comparisons among subjects "
                            + "with recorded marks.",
                            smallFont));

                } else {
                    document.add(new Paragraph(
                            "Not enough recorded marks to compare subjects. "
                            + "At least two subjects with recorded marks are required.",
                            normalFont));
                }
                
            }


            // 6. SEMESTER-WISE PERFORMANCE

            document.add(new Paragraph(" "));

            addSection(
                    document,
                    "6. SEMESTER-WISE PERFORMANCE TREND",
                    sectionFont);

            if (semesterRows.isEmpty()) {

                document.add(new Paragraph(
                        "No semester enrollment history is available.",
                        normalFont));

            } else {

                PdfPTable trendTable = new PdfPTable(4);

                trendTable.setWidthPercentage(100);

                trendTable.setWidths(
                        new float[]{1f, 1.5f, 1.3f, 1.3f});

                addTableHeader(trendTable, "Semester");
                addTableHeader(trendTable, "Academic Year");
                addTableHeader(trendTable, "Attendance");
                addTableHeader(trendTable, "Marks");

                for (Map<String, Object> semester : semesterRows) {

                    Long semesterId =
                            toLong(semester.get("semesterId"));

                    addTableCell(
                            trendTable,
                            value(semester, "semesterNumber"),
                            normalFont);

                    addTableCell(
                            trendTable,
                            value(semester, "academicYear"),
                            normalFont);

                    try {

                        Map<String, Object> semesterAnalytics =
                                analyticsService.getStudentAnalytics(
                                        studentId, semesterId);

                        addTableCell(
                                trendTable,
                                percent(semesterAnalytics.get(
                                        "attendancePercentage")),
                                normalFont);

                        addTableCell(
                                trendTable,
                                percent(semesterAnalytics.get(
                                        "marksPercentage")),
                                normalFont);

                    } catch (RuntimeException ex) {

                        addTableCell(trendTable, "No data", normalFont);
                        addTableCell(trendTable, "No data", normalFont);
                    }
                }

                document.add(trendTable);
            }

            // 7. ACADEMIC SUPPORT ASSESSMENT

            document.add(new Paragraph(" "));

            addSection(
                    document,
                    "7. ACADEMIC SUPPORT ASSESSMENT",
                    sectionFont);

            String supportLevel =
                    String.valueOf(
                            warning.getOrDefault("supportLevel", "N/A"));

            Color supportColor;

            if ("HIGH".equalsIgnoreCase(supportLevel)) {

                supportColor = new Color(190, 55, 55);

            } else if ("MODERATE".equalsIgnoreCase(supportLevel)) {

                supportColor = new Color(220, 155, 35);

            } else {

                supportColor = new Color(45, 145, 90);
            }

            PdfPTable supportTable = new PdfPTable(1);

            supportTable.setWidthPercentage(100);

            PdfPCell supportCell = new PdfPCell(
                    new Phrase(
                            "SUPPORT LEVEL: " + supportLevel,
                            FontFactory.getFont(
                                    FontFactory.HELVETICA_BOLD,
                                    13,
                                    Color.WHITE)));

            supportCell.setBackgroundColor(supportColor);
            supportCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            supportCell.setPadding(10);
            supportCell.setBorder(Rectangle.NO_BORDER);

            supportTable.addCell(supportCell);

            document.add(supportTable);

            PdfPTable factors = new PdfPTable(2);

            factors.setWidthPercentage(100);

            addDetail(factors, "Attendance below threshold",
                    value(warning, "lowAttendance"),
                    boldFont, normalFont);

            addDetail(factors, "Marks below threshold",
                    value(warning, "lowMarks"),
                    boldFont, normalFont);

            addDetail(factors, "Faculty review required",
                    value(warning, "facultyReviewRequired"),
                    boldFont, normalFont);

            addDetail(factors, "Attendance threshold",
                    percent(warning.get("attendanceThreshold")),
                    boldFont, normalFont);

            addDetail(factors, "Marks threshold",
                    percent(warning.get("marksThreshold")),
                    boldFont, normalFont);

            document.add(factors);

            document.add(new Paragraph(
                    "Recommendation: "
                    + value(warning, "recommendation"),
                    normalFont));

            document.add(new Paragraph(
                    "The support level is based on configured attendance "
                    + "and marks thresholds and available academic records.",
                    smallFont));

            // 8. ACADEMIC GUIDANCE

            document.add(new Paragraph(" "));

            addSection(
                    document,
                    "8. ACADEMIC GUIDANCE",
                    sectionFont);

            document.add(new Paragraph(
                    "Review the subject comparison and prioritize "
                    + "additional practice in the subject with the lowest "
                    + "recorded marks percentage. Continue maintaining "
                    + "attendance and review upcoming assessments with "
                    + "assigned faculty.",
                    normalFont));

            document.add(new Paragraph(
                    "This guidance is rule-based and uses recorded "
                    + "subject results. It is not an ML prediction "
                    + "or a guaranteed outcome.",
                    smallFont));

            // 9. DISCLAIMER

            document.add(new Paragraph(" "));

            addSection(
                    document,
                    "9. DISCLAIMER",
                    sectionFont);

            document.add(new Paragraph(
                    "This report is generated from academic records "
                    + "currently available in TREKVERSE. CGPA is not "
                    + "displayed because CGPA data is not currently "
                    + "stored or calculated by the application. "
                    + "Semester trends are shown only for semesters "
                    + "with enrollment records. Support indicators "
                    + "and recommendations are guidance estimates, "
                    + "not official university results. Please verify "
                    + "all information with authorized institutional "
                    + "records. Support thresholds require institutional "
                    + "approval.",
                    smallFont));

            document.close();

            return output.toByteArray();

        } catch (DocumentException e) {

            throw new RuntimeException(
                    "Unable to generate PDF report.", e);

        } catch (Exception e) {

            throw new RuntimeException(
                    "Error while generating student report.", e);

        } finally {

            if (document.isOpen()) {
                document.close();
            }
        }
    }

    // LOAD SEMESTER HISTORY

    private List<Map<String, Object>> loadSemesterRows(Long studentId) {

        String sql =
                "SELECT DISTINCT sem.semester_id AS semesterId, " +
                "sem.semester_number AS semesterNumber, " +
                "sem.academic_year AS academicYear, " +
                "sem.start_date AS startDate " +
                "FROM student_enrollments se " +
                "JOIN semesters sem ON se.semester_id = sem.semester_id " +
                "WHERE se.student_id = ? " +
                "ORDER BY sem.start_date, sem.semester_number";

        return jdbcTemplate.queryForList(sql, studentId);
    }

    // LOAD AVAILABLE ACADEMIC DATA PERIOD

    private Map<String, Object> loadDataPeriod(Long studentId) {

        String sql =
                "SELECT MIN(record_date) AS fromDate, " +
                "MAX(record_date) AS toDate FROM (" +

                " SELECT a.attendance_date AS record_date " +
                " FROM attendance a " +
                " JOIN student_enrollments se " +
                " ON a.enrollment_id = se.enrollment_id " +
                " WHERE se.student_id = ? " +

                " UNION ALL " +

                " SELECT m.assessment_date AS record_date " +
                " FROM marks m " +
                " JOIN student_enrollments se " +
                " ON m.enrollment_id = se.enrollment_id " +
                " WHERE se.student_id = ? " +
                " AND m.assessment_date IS NOT NULL" +

                ") academic_dates";

        Map<String, Object> result =
                jdbcTemplate.queryForMap(sql, studentId, studentId);

        if (result.get("fromDate") == null) {
            result.put("fromDate", "N/A");
            result.put("toDate", "N/A");
        }

        return result;
    }

    // EXTRACT SUBJECT DATA

    private List<Map<String, Object>> extractSubjectRows(Object data) {

        List<Map<String, Object>> rows = new ArrayList<>();

        if (data instanceof List<?> list) {

            for (Object item : list) {

                if (item instanceof Map<?, ?> map) {

                    Map<String, Object> row = new LinkedHashMap<>();

                    for (Map.Entry<?, ?> entry : map.entrySet()) {

                        row.put(
                                String.valueOf(entry.getKey()),
                                entry.getValue());
                    }

                    rows.add(row);
                }
            }
        }

        return rows;
    }

    private boolean hasRecordedMarks(Map<String, Object> subject) {

        return number(subject.get("maximumMarks")) > 0;
    }

    private double number(Object value) {

        if (value == null) {
            return 0.0;
        }

        try {
            return Double.parseDouble(value.toString());

        } catch (NumberFormatException ex) {
            return 0.0;
        }
    }

    private Long toLong(Object value) {

        if (value instanceof Number number) {
            return number.longValue();
        }

        return value == null
                ? null
                : Long.valueOf(value.toString());
    }

    private String percent(Object value) {

        if (value == null || "N/A".equals(value.toString())) {
            return "N/A";
        }

        return String.format("%.2f%%", number(value));
    }

    private String value(
            Map<String, Object> map,
            String key) {

        Object result = map.get(key);

        return result == null
                ? "N/A"
                : String.valueOf(result);
    }

    // CENTERED TEXT

    private void addCentered(
            Document document,
            String text,
            Font font,
            float spacingAfter) throws DocumentException {

        Paragraph paragraph = new Paragraph(text, font);

        paragraph.setAlignment(Element.ALIGN_CENTER);
        paragraph.setSpacingAfter(spacingAfter);

        document.add(paragraph);
    }

    // SECTION HEADING

    private void addSection(
            Document document,
            String heading,
            Font font) throws DocumentException {

        PdfPTable table = new PdfPTable(1);

        table.setWidthPercentage(100);
        table.setSpacingBefore(8);
        table.setSpacingAfter(8);

        PdfPCell cell = new PdfPCell(
                new Phrase(heading, font));

        cell.setBackgroundColor(NAVY);
        cell.setPadding(8);
        cell.setBorder(Rectangle.NO_BORDER);

        table.addCell(cell);

        document.add(table);
    }

    // DETAIL ROW

    private void addDetail(
            PdfPTable table,
            String label,
            Object value,
            Font labelFont,
            Font valueFont) {

        PdfPCell labelCell = new PdfPCell(
                new Phrase(label, labelFont));

        labelCell.setBackgroundColor(LIGHT_BLUE);
        labelCell.setPadding(7);

        PdfPCell valueCell = new PdfPCell(
                new Phrase(
                        value == null
                                ? "N/A"
                                : String.valueOf(value),
                        valueFont));

        valueCell.setPadding(7);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    // SUMMARY CARD

    private void addSummaryCard(
            PdfPTable table,
            String label,
            Object value,
            Font normalFont,
            Font boldFont) {

        PdfPCell cell = new PdfPCell();

        cell.setBackgroundColor(LIGHT_GREY);
        cell.setPadding(12);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        Paragraph heading = new Paragraph(label, normalFont);

        heading.setAlignment(Element.ALIGN_CENTER);

        Paragraph number = new Paragraph(
                String.valueOf(value),
                boldFont);

        number.setAlignment(Element.ALIGN_CENTER);

        cell.addElement(heading);
        cell.addElement(number);

        table.addCell(cell);
    }

    // TABLE HEADER

    private void addTableHeader(
            PdfPTable table,
            String heading) {

        Font headerFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD,
                9,
                Color.WHITE);

        PdfPCell cell = new PdfPCell(
                new Phrase(heading, headerFont));

        cell.setBackgroundColor(BLUE);
        cell.setPadding(7);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        table.addCell(cell);
    }

    // TABLE CELL

    private void addTableCell(
            PdfPTable table,
            Object value,
            Font font) {

        PdfPCell cell = new PdfPCell(
                new Phrase(
                        value == null
                                ? "N/A"
                                : String.valueOf(value),
                        font));

        cell.setPadding(7);

        table.addCell(cell);
    }

    // PAGE NUMBER FOOTER

    private static class FooterEvent
            extends PdfPageEventHelper {

        @Override
        public void onEndPage(
                PdfWriter writer,
                Document document) {

            Font footerFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    8,
                    DARK_GREY);

            Phrase footer = new Phrase(
                    "TREKVERSE | Academic Report | Page "
                    + writer.getPageNumber(),
                    footerFont);

            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_CENTER,
                    footer,
                    (document.left() + document.right()) / 2,
                    document.bottom() - 20,
                    0);
        }
    }
}
