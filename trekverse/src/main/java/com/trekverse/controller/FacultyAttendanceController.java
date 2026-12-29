
package com.trekverse.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.trekverse.entity.Attendance;
import com.trekverse.entity.AttendanceStatus;
import com.trekverse.repository.AttendanceRepository;
import com.trekverse.service.FacultyDashboardService;

@RestController
@RequestMapping("/api/attendance/faculty")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyAttendanceController {

    private final JdbcTemplate jdbcTemplate;
    private final AttendanceRepository attendanceRepository;
    private final FacultyDashboardService facultyDashboardService;

    public FacultyAttendanceController(
            JdbcTemplate jdbcTemplate,
            AttendanceRepository attendanceRepository,
            FacultyDashboardService facultyDashboardService) {
        this.jdbcTemplate = jdbcTemplate;
        this.attendanceRepository = attendanceRepository;
        this.facultyDashboardService = facultyDashboardService;
    }

    @GetMapping("/subjects")
    public List<Map<String, Object>> getAssignedSubjects(
            Authentication authentication) {

        Long facultyId = facultyDashboardService
                .getFacultyIdByEmail(authentication.getName());

        return jdbcTemplate.queryForList("""
                SELECT DISTINCT
                    se.subject_id AS subjectId,
                    sub.subject_name AS subjectName,
                    se.semester_id AS semesterId,
                    sem.semester_number AS semesterNumber,
                    sem.academic_year AS academicYear
                FROM student_enrollments se
                JOIN subjects sub
                    ON sub.subject_id = se.subject_id
                JOIN semesters sem
                    ON sem.semester_id = se.semester_id
                WHERE se.faculty_id = ?
                ORDER BY sub.subject_name, sem.semester_number
                """, facultyId);
    }

    @GetMapping("/roster")
    public List<Map<String, Object>> getRoster(
            @RequestParam Long subjectId,
            @RequestParam Long semesterId,
            @RequestParam LocalDate date,
            Authentication authentication) {

        Long facultyId = facultyDashboardService
                .getFacultyIdByEmail(authentication.getName());

        return jdbcTemplate.queryForList("""
                SELECT
                    se.enrollment_id AS enrollmentId,
                    s.student_id AS studentId,
                    s.roll_number AS rollNumber,
                    u.full_name AS studentName,
                    a.status AS status
                FROM student_enrollments se
                JOIN students s
                    ON s.student_id = se.student_id
                JOIN users u
                    ON u.user_id = s.user_id
                LEFT JOIN attendance a
                    ON a.enrollment_id = se.enrollment_id
                    AND a.attendance_date = ?
                WHERE se.faculty_id = ?
                    AND se.subject_id = ?
                    AND se.semester_id = ?
                ORDER BY u.full_name
                """, date, facultyId, subjectId, semesterId);
    }

    @PostMapping("/bulk")
    @Transactional
    public Map<String, Object> saveAttendance(
            @RequestBody BulkAttendanceRequest request,
            Authentication authentication) {

        if (request == null
                || request.date() == null
                || request.subjectId() == null
                || request.semesterId() == null
                || request.records() == null
                || request.records().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subject, semester, date and attendance records are required.");
        }

        if (request.date().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attendance date cannot be in the future.");
        }

        Long facultyId = facultyDashboardService
                .getFacultyIdByEmail(authentication.getName());

        List<Attendance> toSave = new ArrayList<>();

        for (AttendanceEntry entry : request.records()) {

            if (entry.enrollmentId() == null || entry.status() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Every student must have an attendance status.");
            }

            Integer assigned = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM student_enrollments
                    WHERE enrollment_id = ?
                      AND faculty_id = ?
                      AND subject_id = ?
                      AND semester_id = ?
                    """,
                    Integer.class,
                    entry.enrollmentId(),
                    facultyId,
                    request.subjectId(),
                    request.semesterId());

            if (assigned == null || assigned == 0) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only mark attendance for your assigned students.");
            }

            Attendance attendance = attendanceRepository
                    .findByEnrollmentIdAndAttendanceDate(
                            entry.enrollmentId(), request.date())
                    .stream()
                    .findFirst()
                    .orElseGet(Attendance::new);

            attendance.setEnrollmentId(entry.enrollmentId());
            attendance.setAttendanceDate(request.date());
            attendance.setStatus(entry.status());

            toSave.add(attendance);
        }

        attendanceRepository.saveAll(toSave);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "Attendance saved successfully.");
        result.put("savedCount", toSave.size());
        result.put("date", request.date());

        return result;
    }

    public record BulkAttendanceRequest(
            Long subjectId,
            Long semesterId,
            LocalDate date,
            List<AttendanceEntry> records) {
    }

    public record AttendanceEntry(
            Long enrollmentId,
            AttendanceStatus status) {
    }
}
