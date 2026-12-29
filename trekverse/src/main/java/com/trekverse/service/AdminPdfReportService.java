
package com.trekverse.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

@Service
public class AdminPdfReportService {

    private final AdminAnalyticsService adminAnalyticsService;

    private static final Color NAVY = new Color(23, 52, 95);
    private static final Color BLUE = new Color(42, 103, 180);
    private static final Color LIGHT_BLUE = new Color(235, 242, 251);
    private static final Color GREY = new Color(85, 95, 110);

    public AdminPdfReportService(
            AdminAnalyticsService adminAnalyticsService) {
        this.adminAnalyticsService = adminAnalyticsService;
    }

    public byte[] generateAdminReport() {

        Map<String, Object> analytics =
                adminAnalyticsService.getAdminAnalytics();

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Document document =
                new Document(PageSize.A4, 40, 40, 45, 45);

        try {
            PdfWriter.getInstance(document, output);
            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 24, NAVY);

            Font subtitleFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 10, GREY);

            Font sectionFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 12, Color.WHITE);

            Font normalFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 9, Color.BLACK);

            Font boldFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 9, NAVY);

            // REPORT HEADER

            Paragraph title = new Paragraph("TREKVERSE", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "ADMINISTRATOR ACADEMIC ANALYTICS REPORT",
                    subtitleFont);

            subtitle.setAlignment(Element.ALIGN_CENTER);
            document.add(subtitle);

            Paragraph generatedDate = new Paragraph(
                    "Generated on: " + LocalDate.now(),
                    subtitleFont);

            generatedDate.setAlignment(Element.ALIGN_CENTER);
            document.add(generatedDate);

            document.add(new Paragraph(" "));

            // 1. OVERALL SUMMARY

            addSection(document, "1. OVERALL SUMMARY", sectionFont);

            PdfPTable summary = new PdfPTable(2);
            summary.setWidthPercentage(100);
            summary.setSpacingAfter(12);

            addDetail(summary, "Total Students",
                    analytics.get("totalStudents"), boldFont, normalFont);

            addDetail(summary, "Total Faculty",
                    analytics.get("totalFaculty"), boldFont, normalFont);

            addDetail(summary, "Total Departments",
                    analytics.get("totalDepartments"), boldFont, normalFont);

            addDetail(summary, "Total Subjects",
                    analytics.get("totalSubjects"), boldFont, normalFont);

            addDetail(summary, "Total Semesters",
                    analytics.get("totalSemesters"), boldFont, normalFont);

            addDetail(summary, "Total Enrollments",
                    analytics.get("totalEnrollments"), boldFont, normalFont);

            document.add(summary);

            // 2. ACADEMIC PERFORMANCE

            addSection(document,
                    "2. OVERALL ACADEMIC PERFORMANCE", sectionFont);

            PdfPTable performance = new PdfPTable(2);
            performance.setWidthPercentage(100);
            performance.setSpacingAfter(12);

            addDetail(performance, "Overall Attendance",
                    percentage(analytics.get(
                            "overallAttendancePercentage")),
                    boldFont, normalFont);

            addDetail(performance, "Overall Marks",
                    percentage(analytics.get(
                            "overallMarksPercentage")),
                    boldFont, normalFont);

            addDetail(performance, "Attendance Threshold",
                    percentage(analytics.get("attendanceThreshold")),
                    boldFont, normalFont);

            addDetail(performance, "Marks Threshold",
                    percentage(analytics.get("marksThreshold")),
                    boldFont, normalFont);

            document.add(performance);

            document.add(new Paragraph(
                    value(analytics.get("thresholdNote")), normalFont));

            document.add(new Paragraph(" "));

            // 3. SUPPORT DISTRIBUTION

            addSection(document,
                    "3. STUDENT SUPPORT DISTRIBUTION", sectionFont);

            Object supportObject = analytics.get("supportDistribution");

            PdfPTable supportTable = new PdfPTable(2);
            supportTable.setWidthPercentage(100);
            supportTable.setSpacingAfter(12);

            addTableHeader(supportTable, "Support Category");
            addTableHeader(supportTable, "Student Count");

            if (supportObject instanceof Map<?, ?> supportMap) {

                addTableRow(supportTable, "High Support",
                        supportMap.get("HIGH"), normalFont);

                addTableRow(supportTable, "Moderate Support",
                        supportMap.get("MODERATE"), normalFont);

                addTableRow(supportTable, "Low Support",
                        supportMap.get("LOW"), normalFont);

                addTableRow(supportTable, "No Data",
                        supportMap.get("NO_DATA"), normalFont);
            }

            document.add(supportTable);

            // 4. DEPARTMENT DISTRIBUTION

            addSection(document,
                    "4. DEPARTMENT DISTRIBUTION", sectionFont);

            List<Map<?, ?>> departments =
                    asMapList(analytics.get("departmentDistribution"));

            PdfPTable departmentTable = new PdfPTable(3);
            departmentTable.setWidthPercentage(100);
            departmentTable.setWidths(new float[]{2f, 1.5f, 1f});
            departmentTable.setSpacingAfter(12);

            addTableHeader(departmentTable, "Department");
            addTableHeader(departmentTable, "Department Code");
            addTableHeader(departmentTable, "Students");

            if (departments.isEmpty()) {
                addTableRow(departmentTable,
                        "No department data available", "", normalFont);
            } else {
                for (Map<?, ?> department : departments) {
                    addTableRow(
                            departmentTable,
                            department.get("departmentName"),
                            department.get("departmentCode"),
                            department.get("studentCount"),
                            normalFont);
                }
            }

            document.add(departmentTable);

            // 5. SEMESTER PERFORMANCE

            addSection(document,
                    "5. SEMESTER-WISE PERFORMANCE", sectionFont);

            List<Map<?, ?>> semesters =
                    asMapList(analytics.get("semesterPerformance"));

            PdfPTable semesterTable = new PdfPTable(4);
            semesterTable.setWidthPercentage(100);
            semesterTable.setWidths(new float[]{1f, 1.5f, 1.3f, 1.3f});
            semesterTable.setSpacingAfter(12);

            addTableHeader(semesterTable, "Semester");
            addTableHeader(semesterTable, "Enrollments");
            addTableHeader(semesterTable, "Attendance");
            addTableHeader(semesterTable, "Marks");

            if (semesters.isEmpty()) {
                addTableRow(semesterTable,
                        "No semester data available", "", "", "",
                        normalFont);
            } else {
                for (Map<?, ?> semester : semesters) {
                    addTableRow(
                            semesterTable,
                            semester.get("semesterNumber"),
                            semester.get("enrollmentCount"),
                            percentage(semester.get("attendancePercentage")),
                            percentage(semester.get("marksPercentage")),
                            normalFont);
                }
            }

            document.add(semesterTable);

            // 6. SUBJECT PERFORMANCE

            addSection(document,
                    "6. SUBJECT-WISE PERFORMANCE", sectionFont);

            List<Map<?, ?>> subjects =
                    asMapList(analytics.get("subjectPerformance"));

            PdfPTable subjectTable = new PdfPTable(4);
            subjectTable.setWidthPercentage(100);
            subjectTable.setWidths(new float[]{2.2f, 1.2f, 1.2f, 1.2f});
            subjectTable.setSpacingAfter(12);

            addTableHeader(subjectTable, "Subject");
            addTableHeader(subjectTable, "Enrollments");
            addTableHeader(subjectTable, "Attendance");
            addTableHeader(subjectTable, "Marks");

            if (subjects.isEmpty()) {
                addTableRow(subjectTable,
                        "No subject data available", "", "", "",
                        normalFont);
            } else {
                for (Map<?, ?> subject : subjects) {
                    addTableRow(
                            subjectTable,
                            subject.get("subjectName"),
                            subject.get("enrollmentCount"),
                            percentage(subject.get("attendancePercentage")),
                            percentage(subject.get("marksPercentage")),
                            normalFont);
                }
            }

            document.add(subjectTable);

            // 7. ASSIGNMENT ANALYTICS

            addSection(document,
                    "7. ASSIGNMENT ANALYTICS", sectionFont);

            Object assignmentObject =
                    analytics.get("assignmentAnalytics");

            PdfPTable assignmentTable = new PdfPTable(2);
            assignmentTable.setWidthPercentage(100);
            assignmentTable.setSpacingAfter(12);

            if (assignmentObject instanceof Map<?, ?> assignment) {

                addDetail(assignmentTable, "Total Assignments",
                        assignment.get("totalAssignments"),
                        boldFont, normalFont);

                addDetail(assignmentTable, "Upcoming Assignments",
                        assignment.get("upcomingAssignments"),
                        boldFont, normalFont);

                addDetail(assignmentTable, "Completion Percentage",
                        percentage(assignment.get("completionPercentage")),
                        boldFont, normalFont);

                addDetail(assignmentTable, "Submission Information",
                        assignment.get("completionNote"),
                        boldFont, normalFont);
            } else {
                addDetail(assignmentTable, "Assignment Information",
                        "Not available", boldFont, normalFont);
            }

            document.add(assignmentTable);

            // 8. DATA QUALITY

            addSection(document,
                    "8. DATA QUALITY SUMMARY", sectionFont);

            Object qualityObject = analytics.get("dataQuality");

            PdfPTable qualityTable = new PdfPTable(2);
            qualityTable.setWidthPercentage(100);

            if (qualityObject instanceof Map<?, ?> quality) {

                addDetail(qualityTable,
                        "Enrollments Without Attendance",
                        quality.get("enrollmentsWithoutAttendance"),
                        boldFont, normalFont);

                addDetail(qualityTable,
                        "Enrollments Without Marks",
                        quality.get("enrollmentsWithoutMarks"),
                        boldFont, normalFont);
            }

            document.add(qualityTable);

            // REPORT FOOTER NOTE

            document.add(new Paragraph(" "));
            Paragraph note = new Paragraph(
                    "Note: This report is generated from the academic "
                    + "records currently available in the TREKVERSE system. "
                    + "Missing records may affect the displayed analytics.",
                    subtitleFont);

            document.add(note);

            document.close();

            return output.toByteArray();

        } catch (DocumentException exception) {

            if (document.isOpen()) {
                document.close();
            }

            throw new RuntimeException(
                    "Unable to generate administrator PDF report.",
                    exception);
        }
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

        PdfPCell cell = new PdfPCell(new Phrase(heading, font));
        cell.setBackgroundColor(BLUE);
        cell.setPadding(7);
        cell.setBorderColor(BLUE);

        table.addCell(cell);
        document.add(table);
    }

    // DETAIL TABLE ROW

    private void addDetail(
            PdfPTable table,
            String label,
            Object value,
            Font labelFont,
            Font valueFont) {

        PdfPCell labelCell =
                new PdfPCell(new Phrase(label, labelFont));

        labelCell.setBackgroundColor(LIGHT_BLUE);
        labelCell.setPadding(7);

        PdfPCell valueCell =
                new PdfPCell(new Phrase(value(value), valueFont));

        valueCell.setPadding(7);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    // TABLE HEADER

    private void addTableHeader(
            PdfPTable table,
            String heading) {

        Font headerFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 8, Color.WHITE);

        PdfPCell cell = new PdfPCell(new Phrase(heading, headerFont));
        cell.setBackgroundColor(NAVY);
        cell.setPadding(6);

        table.addCell(cell);
    }

    // TABLE ROW - TWO COLUMNS

    private void addTableRow(
            PdfPTable table,
            Object first,
            Object second,
            Font font) {

        addCell(table, first, font);
        addCell(table, second, font);
    }

    // TABLE ROW - THREE COLUMNS

    private void addTableRow(
            PdfPTable table,
            Object first,
            Object second,
            Object third,
            Font font) {

        addCell(table, first, font);
        addCell(table, second, font);
        addCell(table, third, font);
    }

    // TABLE ROW - FOUR COLUMNS

    private void addTableRow(
            PdfPTable table,
            Object first,
            Object second,
            Object third,
            Object fourth,
            Font font) {

        addCell(table, first, font);
        addCell(table, second, font);
        addCell(table, third, font);
        addCell(table, fourth, font);
    }

    private void addCell(
            PdfPTable table,
            Object value,
            Font font) {

        PdfPCell cell =
                new PdfPCell(new Phrase(value(value), font));

        cell.setPadding(6);
        table.addCell(cell);
    }

    // SAFE LIST CONVERSION
    // This avoids the List<Map<capture...>> type mismatch.

    private List<Map<?, ?>> asMapList(Object value) {

        List<Map<?, ?>> result = new ArrayList<>();

        if (!(value instanceof List<?> list)) {
            return result;
        }

        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                result.add(map);
            }
        }

        return result;
    }

    // SAFE VALUE CONVERSION

    private String value(Object value) {

        if (value == null) {
            return "Not available";
        }

        String text = String.valueOf(value);

        if (text.isBlank()) {
            return "Not available";
        }

        return text;
    }

    // PERCENTAGE FORMAT

    private String percentage(Object value) {

        if (value == null) {
            return "Not available";
        }

        try {
            return String.format("%.2f%%",
                    Double.parseDouble(String.valueOf(value)));
        } catch (NumberFormatException exception) {
            return "Not available";
        }
    }
}
