
package com.trekverse.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FacultyDashboardService {

    private final JdbcTemplate jdbcTemplate;
    private final EarlyWarningService earlyWarningService;

    public FacultyDashboardService(
            JdbcTemplate jdbcTemplate,
            EarlyWarningService earlyWarningService) {
        this.jdbcTemplate = jdbcTemplate;
        this.earlyWarningService = earlyWarningService;
    }

    // 1. FACULTY DASHBOARD SUMMARY
    public Map<String, Object> getDashboard(Long facultyId) {

        Map<String, Object> dashboard = new LinkedHashMap<>();

        Integer totalStudents = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(DISTINCT student_id)
                FROM student_enrollments
                WHERE faculty_id = ?
                """,
                Integer.class, facultyId);

        Integer totalEnrollments = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM student_enrollments
                WHERE faculty_id = ?
                """,
                Integer.class, facultyId);

        Double classAverage = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(AVG(mark_totals.percentage), 0)
                FROM (
                    SELECT se.student_id, se.subject_id, se.semester_id,
                           SUM(m.marks_obtained) * 100.0 /
                           NULLIF(SUM(m.maximum_marks), 0) AS percentage
                    FROM student_enrollments se
                    JOIN marks m ON m.enrollment_id = se.enrollment_id
                    WHERE se.faculty_id = ?
                    GROUP BY se.student_id, se.subject_id, se.semester_id
                ) mark_totals
                """,
                Double.class, facultyId);

        Double attendanceAverage = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(AVG(attendance_totals.percentage), 0)
                FROM (
                    SELECT se.student_id, se.subject_id, se.semester_id,
                           SUM(CASE WHEN a.status = 'PRESENT'
                               THEN 1 ELSE 0 END) * 100.0 / COUNT(*) AS percentage
                    FROM student_enrollments se
                    JOIN attendance a ON a.enrollment_id = se.enrollment_id
                    WHERE se.faculty_id = ?
                    GROUP BY se.student_id, se.subject_id, se.semester_id
                ) attendance_totals
                """,
                Double.class, facultyId);

        int lowSupport = 0;
        int moderateSupport = 0;
        int highSupport = 0;

        List<Long> studentIds = jdbcTemplate.queryForList(
                """
                SELECT DISTINCT student_id
                FROM student_enrollments
                WHERE faculty_id = ?
                """,
                Long.class, facultyId);

        for (Long studentId : studentIds) {
            Map<String, Object> warning =
                    earlyWarningService.evaluateStudent(studentId);

            String supportLevel =
                    String.valueOf(warning.get("supportLevel"));

            switch (supportLevel.toUpperCase()) {
                case "LOW" -> lowSupport++;
                case "MODERATE" -> moderateSupport++;
                case "HIGH" -> highSupport++;
                default -> {
                }
            }
        }

        dashboard.put("facultyId", facultyId);
        dashboard.put("totalStudents",
                totalStudents == null ? 0 : totalStudents);
        dashboard.put("totalEnrollments",
                totalEnrollments == null ? 0 : totalEnrollments);
        dashboard.put("classAverageMarksPercentage",
                classAverage == null ? 0.0 : classAverage);
        dashboard.put("averageAttendancePercentage",
                attendanceAverage == null ? 0.0 : attendanceAverage);

        dashboard.put("supportDistribution", Map.of(
                "low", lowSupport,
                "moderate", moderateSupport,
                "high", highSupport));

        dashboard.put("thresholdNote",
                "Support thresholds are provisional and require institutional approval.");

        return dashboard;
    }

    // 2. GET FACULTY ID USING LOGGED-IN FACULTY EMAIL
    public Long getFacultyIdByEmail(String email) {

        List<Long> facultyIds = jdbcTemplate.queryForList(
                """
                SELECT f.faculty_id
                FROM faculty f
                JOIN users u ON u.user_id = f.user_id
                WHERE u.email = ?
                  AND UPPER(u.role) = 'FACULTY'
                """,
                Long.class, email);

        if (facultyIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Faculty record not found");
        }

        return facultyIds.get(0);
    }

    // 3. GET STUDENTS ASSIGNED TO A FACULTY MEMBER
    public List<Map<String, Object>> getAssignedStudentsForFaculty(
            String facultyEmail) {

        Long facultyId = getFacultyIdByEmail(facultyEmail);

        return jdbcTemplate.queryForList(
                """
                SELECT
                    se.enrollment_id AS enrollmentId,
                    s.student_id AS studentId,
                    student_user.full_name AS studentName,
                    s.roll_number AS rollNumber,
                    sub.subject_code AS subjectCode,
                    sub.subject_name AS subjectName,
                    sem.semester_number AS semesterNumber,
                    sem.academic_year AS academicYear,

                    COALESCE((
                        SELECT SUM(
                            CASE WHEN a.status = 'PRESENT'
                            THEN 1 ELSE 0 END
                        ) * 100.0 / NULLIF(COUNT(*), 0)
                        FROM attendance a
                        WHERE a.enrollment_id = se.enrollment_id
                    ), 0) AS attendancePercentage,

                    COALESCE((
                        SELECT SUM(m.marks_obtained) * 100.0 /
                               NULLIF(SUM(m.maximum_marks), 0)
                        FROM marks m
                        WHERE m.enrollment_id = se.enrollment_id
                    ), 0) AS marksPercentage

                FROM student_enrollments se
                JOIN students s ON s.student_id = se.student_id
                JOIN users student_user ON student_user.user_id = s.user_id
                JOIN subjects sub ON sub.subject_id = se.subject_id
                JOIN semesters sem ON sem.semester_id = se.semester_id
                WHERE se.faculty_id = ?
                ORDER BY student_user.full_name, sub.subject_name
                """,
                facultyId);
    }

    // 4. VERIFY WHETHER A STUDENT IS ASSIGNED TO THIS FACULTY
    public boolean isStudentAssignedToFaculty(
            String facultyEmail,
            Long studentId) {

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM student_enrollments se
                JOIN faculty f ON f.faculty_id = se.faculty_id
                JOIN users u ON u.user_id = f.user_id
                WHERE u.email = ?
                  AND UPPER(u.role) = 'FACULTY'
                  AND se.student_id = ?
                """,
                Integer.class, facultyEmail, studentId);

        return count != null && count > 0;
    }

    // 5. FACULTY-SCOPED STUDENT ANALYTICS
    public Map<String, Object> getStudentAnalyticsForFaculty(
            String facultyEmail,
            Long studentId) {

        List<Map<String, Object>> enrollments = jdbcTemplate.queryForList(
                """
                SELECT
                    se.enrollment_id,
                    se.subject_id,
                    se.semester_id,
                    sub.subject_name
                FROM student_enrollments se
                JOIN faculty f ON f.faculty_id = se.faculty_id
                JOIN users u ON u.user_id = f.user_id
                JOIN subjects sub ON sub.subject_id = se.subject_id
                WHERE u.email = ?
                  AND UPPER(u.role) = 'FACULTY'
                  AND se.student_id = ?
                ORDER BY sub.subject_name
                """,
                facultyEmail, studentId);

        if (enrollments.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No enrollments found for this student under your faculty account");
        }

        int totalPresent = 0;
        int totalAbsent = 0;
        int totalLeave = 0;

        BigDecimal totalObtained = BigDecimal.ZERO;
        BigDecimal totalMaximum = BigDecimal.ZERO;

        List<Map<String, Object>> subjectResults = new ArrayList<>();

        for (Map<String, Object> enrollment : enrollments) {

            Long enrollmentId =
                    ((Number) enrollment.get("enrollment_id")).longValue();

            Long subjectId =
                    ((Number) enrollment.get("subject_id")).longValue();

            Long semesterId =
                    ((Number) enrollment.get("semester_id")).longValue();

            String subjectName =
                    String.valueOf(enrollment.get("subject_name"));

            Map<String, Object> attendance = jdbcTemplate.queryForMap(
                    """
                    SELECT
                        COALESCE(SUM(CASE WHEN status = 'PRESENT'
                            THEN 1 ELSE 0 END), 0) AS presentDays,
                        COALESCE(SUM(CASE WHEN status = 'ABSENT'
                            THEN 1 ELSE 0 END), 0) AS absentDays,
                        COALESCE(SUM(CASE WHEN status = 'LEAVE'
                            THEN 1 ELSE 0 END), 0) AS leaveDays
                    FROM attendance
                    WHERE enrollment_id = ?
                    """,
                    enrollmentId);

            int present = ((Number) attendance.get("presentDays")).intValue();
            int absent = ((Number) attendance.get("absentDays")).intValue();
            int leave = ((Number) attendance.get("leaveDays")).intValue();

            totalPresent += present;
            totalAbsent += absent;
            totalLeave += leave;

            int attendanceDenominator = present + absent;

            BigDecimal attendancePercentage =
                    attendanceDenominator == 0
                    ? BigDecimal.ZERO
                    : BigDecimal.valueOf(present)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(
                            BigDecimal.valueOf(attendanceDenominator),
                            2, RoundingMode.HALF_UP);

            Map<String, Object> marks = jdbcTemplate.queryForMap(
                    """
                    SELECT
                        COALESCE(SUM(marks_obtained), 0) AS obtained,
                        COALESCE(SUM(maximum_marks), 0) AS maximum
                    FROM marks
                    WHERE enrollment_id = ?
                    """,
                    enrollmentId);

            BigDecimal obtained = toBigDecimal(marks.get("obtained"));
            BigDecimal maximum = toBigDecimal(marks.get("maximum"));

            totalObtained = totalObtained.add(obtained);
            totalMaximum = totalMaximum.add(maximum);

            BigDecimal marksPercentage =
                    maximum.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : obtained.multiply(BigDecimal.valueOf(100))
                        .divide(maximum, 2, RoundingMode.HALF_UP);

            Map<String, Object> subjectData = new LinkedHashMap<>();

            subjectData.put("subjectId", subjectId);
            subjectData.put("subjectName", subjectName);
            subjectData.put("semesterId", semesterId);
            subjectData.put("attendancePercentage", attendancePercentage);
            subjectData.put("presentDays", present);
            subjectData.put("absentDays", absent);
            subjectData.put("leaveDays", leave);
            subjectData.put("marksObtained", obtained);
            subjectData.put("maximumMarks", maximum);
            subjectData.put("marksPercentage", marksPercentage);

            subjectResults.add(subjectData);
        }

        int attendanceDenominator = totalPresent + totalAbsent;

        BigDecimal overallAttendance =
                attendanceDenominator == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(totalPresent)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                        BigDecimal.valueOf(attendanceDenominator),
                        2, RoundingMode.HALF_UP);

        BigDecimal overallMarks =
                totalMaximum.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : totalObtained.multiply(BigDecimal.valueOf(100))
                    .divide(totalMaximum, 2, RoundingMode.HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("studentId", studentId);
        result.put("semesterId", null);
        result.put("totalSubjects", enrollments.size());
        result.put("attendancePercentage", overallAttendance);
        result.put("marksPercentage", overallMarks);
        result.put("presentDays", totalPresent);
        result.put("absentDays", totalAbsent);
        result.put("leaveDays", totalLeave);
        result.put("totalMarksObtained", totalObtained);
        result.put("totalMaximumMarks", totalMaximum);
        result.put("subjectPerformance", subjectResults);

        return result;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }

        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }

        return new BigDecimal(value.toString());
    }
}
