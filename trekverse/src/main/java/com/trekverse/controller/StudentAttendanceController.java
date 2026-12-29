
package com.trekverse.controller;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.trekverse.entity.Student;
import com.trekverse.entity.User;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;

@RestController
@RequestMapping("/api/student-attendance")
@PreAuthorize("hasRole('STUDENT')")
public class StudentAttendanceController {

    private final JdbcTemplate jdbcTemplate;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public StudentAttendanceController(
            JdbcTemplate jdbcTemplate,
            StudentRepository studentRepository,
            UserRepository userRepository) {

        this.jdbcTemplate = jdbcTemplate;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/my-records")
    public List<Map<String, Object>> getMyAttendance(
            Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logged-in user not found"));

        Student student = studentRepository.findByUserId(user.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student profile not found"));

        return jdbcTemplate.queryForList("""
                SELECT
                    sub.subject_id AS subjectId,
                    sub.subject_code AS subjectCode,
                    sub.subject_name AS subjectName,

                    sem.semester_id AS semesterId,
                    sem.semester_number AS semesterNumber,
                    sem.academic_year AS academicYear,

                    COUNT(a.attendance_id) AS totalClasses,

                    SUM(
                        CASE
                            WHEN UPPER(TRIM(a.status)) = 'PRESENT'
                            THEN 1 ELSE 0
                        END
                    ) AS present,

                    SUM(
                        CASE
                            WHEN UPPER(TRIM(a.status)) = 'ABSENT'
                            THEN 1 ELSE 0
                        END
                    ) AS absent,

                    ROUND(
                        SUM(
                            CASE
                                WHEN UPPER(TRIM(a.status)) = 'PRESENT'
                                THEN 1 ELSE 0
                            END
                        ) * 100.0 /
                        NULLIF(COUNT(a.attendance_id), 0),
                        2
                    ) AS attendancePercentage

                FROM attendance a

                JOIN student_enrollments se
                    ON se.enrollment_id = a.enrollment_id

                JOIN subjects sub
                    ON sub.subject_id = se.subject_id

                JOIN semesters sem
                    ON sem.semester_id = se.semester_id

                WHERE se.student_id = ?

                GROUP BY
                    sub.subject_id,
                    sub.subject_code,
                    sub.subject_name,
                    sem.semester_id,
                    sem.semester_number,
                    sem.academic_year

                ORDER BY
                    sem.semester_number,
                    sub.subject_name
                """, student.getStudentId());
    }
}
