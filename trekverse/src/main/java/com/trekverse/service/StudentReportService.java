
package com.trekverse.service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import com.trekverse.entity.Student;
import com.trekverse.entity.User;
import com.trekverse.entity.Department;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;
import com.trekverse.repository.DepartmentRepository;

@Service
public class StudentReportService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final StudentAnalyticsService analyticsService;
    private final EarlyWarningService earlyWarningService;

    public StudentReportService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            StudentAnalyticsService analyticsService,
            EarlyWarningService earlyWarningService) {

        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.analyticsService = analyticsService;
        this.earlyWarningService = earlyWarningService;
    }

    public byte[] generateStudentReport(Long studentId) throws Exception {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new RuntimeException("Student not found: " + studentId));

        User user = userRepository.findById(student.getUserId())
                .orElseThrow(() ->
                        new RuntimeException("Student user details not found"));

        Department department = departmentRepository
                .findById(student.getDepartmentId())
                .orElseThrow(() ->
                        new RuntimeException("Department not found"));

        Map<String, Object> analytics =
                analyticsService.getStudentAnalytics(studentId);

        Map<String, Object> warning =
                earlyWarningService.evaluateStudent(studentId);

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        Document document = new Document(PageSize.A4, 40, 40, 40, 40);

        PdfWriter.getInstance(document, outputStream);

        document.open();

        Font titleFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 20);

        Font headingFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 13);

        Font normalFont = FontFactory.getFont(
                FontFactory.HELVETICA, 10);

        Font smallFont = FontFactory.getFont(
                FontFactory.HELVETICA, 9);

        // REPORT HEADER

        Paragraph title = new Paragraph(
                "TREKVERSE", titleFont);

        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);

        Paragraph subtitle = new Paragraph(
                "Academic Performance Monitoring Report",
                headingFont);

        subtitle.setAlignment(Element.ALIGN_CENTER);
        document.add(subtitle);

        document.add(new Paragraph(" "));

        document.add(new Paragraph(
                "Generated Date: " +
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                normalFont));

        document.add(new Paragraph(
                "Data Period: Available academic records",
                normalFont));

        document.add(new Paragraph(" "));

        // STUDENT INFORMATION

        document.add(new Paragraph(
                "1. Student Information", headingFont));

        PdfPTable studentTable = new PdfPTable(2);
        studentTable.setWidthPercentage(100);
        studentTable.setSpacingBefore(8);

        addRow(studentTable, "Student ID",
                String.valueOf(student.getStudentId()));

        addRow(studentTable, "Student Name",
                user.getFullName());

        addRow(studentTable, "Email",
                user.getEmail());

        addRow(studentTable, "Roll Number",
                student.getRollNumber());

        addRow(studentTable, "Department",
                department.getDepartmentName());

        addRow(studentTable, "Department Code",
                department.getDepartmentCode());

        addRow(studentTable, "Admission Year",
                String.valueOf(student.getAdmissionYear()));

        addRow(studentTable, "Current Semester",
                String.valueOf(student.getCurrentSemester()));

        document.add(studentTable);

        document.add(new Paragraph(" "));

        // ACADEMIC PERFORMANCE

        document.add(new Paragraph(
                "2. Academic Performance", headingFont));

        addText(document, "Attendance Percentage",
                analytics.get("attendancePercentage"), normalFont);

        addText(document, "Average Marks Percentage",
                analytics.get("marksPercentage"), normalFont);

        addText(document, "Total Subjects",
                analytics.get("totalSubjects"), normalFont);

        addText(document, "Present Days",
                analytics.get("presentDays"), normalFont);

        addText(document, "Absent Days",
                analytics.get("absentDays"), normalFont);

        addText(document, "Leave Days",
                analytics.get("leaveDays"), normalFont);

        // CGPA IS NOT AVAILABLE IN THE CURRENT ANALYTICS DATA.
        document.add(new Paragraph(
                "CGPA: Not available in the current database records.",
                smallFont));

        document.add(new Paragraph(" "));

        // SUBJECT PERFORMANCE

        document.add(new Paragraph(
                "3. Subject-wise Performance", headingFont));

        PdfPTable subjectTable = new PdfPTable(5);
        subjectTable.setWidthPercentage(100);
        subjectTable.setWidths(new float[]{2.5f, 1.5f, 1.5f, 1f, 1f});

        addHeader(subjectTable, "Subject");
        addHeader(subjectTable, "Attendance");
        addHeader(subjectTable, "Marks");
        addHeader(subjectTable, "Present");
        addHeader(subjectTable, "Absent");

        Object subjectObject = analytics.get("subjectPerformance");

        if (subjectObject instanceof List<?> subjects) {

            for (Object item : subjects) {

                if (item instanceof Map<?, ?> subject) {

                    addCell(subjectTable,
                            subject.get("subjectName"));

                    addCell(subjectTable,
                            percentage(subject.get("attendancePercentage")));

                    addCell(subjectTable,
                            percentage(subject.get("marksPercentage")));

                    addCell(subjectTable,
                            subject.get("presentDays"));

                    addCell(subjectTable,
                            subject.get("absentDays"));
                }
            }
        }

        document.add(subjectTable);

        document.add(new Paragraph(" "));

        // EARLY WARNING

        document.add(new Paragraph(
                "4. Academic Support Assessment", headingFont));

        addText(document, "Support Level",
                warning.get("supportLevel"), normalFont);

        addText(document, "Low Attendance",
                warning.get("lowAttendance"), normalFont);

        addText(document, "Low Marks",
                warning.get("lowMarks"), normalFont);

        addText(document, "Faculty Review Required",
                warning.get("facultyReviewRequired"), normalFont);

        document.add(new Paragraph(
                "Recommendation: " +
                String.valueOf(warning.get("recommendation")),
                normalFont));

        document.add(new Paragraph(" "));

        // DISCLAIMER

        document.add(new Paragraph(
                "5. Important Disclaimer", headingFont));

        document.add(new Paragraph(
                String.valueOf(warning.get("thresholdNote")),
                smallFont));

        document.add(new Paragraph(
                "TREKVERSE academic support indicators are estimates "
                + "based on available academic records. They should be "
                + "reviewed by authorized faculty and considered alongside "
                + "the student's actual academic circumstances. "
                + "This report does not replace official university records.",
                smallFont));

        document.add(new Paragraph(" "));

        Paragraph footer = new Paragraph(
                "Generated by TREKVERSE - Academic Performance Monitoring System",
                smallFont);

        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);

        document.close();

        return outputStream.toByteArray();
    }

    private void addRow(
            PdfPTable table, String label, String value) {

        addCell(table, label);
        addCell(table, value);
    }

    private void addCell(PdfPTable table, Object value) {

        PdfPCell cell = new PdfPCell(
                new Phrase(
                        value == null ? "N/A" : String.valueOf(value)));

        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addHeader(PdfPTable table, String value) {

        PdfPCell cell = new PdfPCell(new Phrase(value));

        cell.setPadding(7);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        table.addCell(cell);
    }

    private void addText(
            Document document,
            String label,
            Object value,
            Font font) throws Exception {

        document.add(new Paragraph(
                label + ": " +
                (value == null ? "N/A" : String.valueOf(value)),
                font));
    }

    private String percentage(Object value) {

        if (value == null) {
            return "N/A";
        }

        return String.format("%.2f%%",
                Double.parseDouble(value.toString()));
    }
}
