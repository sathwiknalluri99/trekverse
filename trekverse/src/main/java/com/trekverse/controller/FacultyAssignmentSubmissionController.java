package com.trekverse.controller;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Assignment;
import com.trekverse.entity.AssignmentSubmission;
import com.trekverse.entity.Faculty;
import com.trekverse.entity.User;

import com.trekverse.repository.AssignmentRepository;
import com.trekverse.repository.FacultyRepository;
import com.trekverse.repository.UserRepository;

import com.trekverse.service.AssignmentFileStorageService;
import com.trekverse.service.FacultyAssignmentSubmissionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/faculty/assignment-submissions")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyAssignmentSubmissionController {

    private final FacultyAssignmentSubmissionService service;
    private final FacultyRepository facultyRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentFileStorageService fileStorageService;

    public FacultyAssignmentSubmissionController(
            FacultyAssignmentSubmissionService service,
            FacultyRepository facultyRepository,
            UserRepository userRepository,
            JdbcTemplate jdbcTemplate,
            AssignmentRepository assignmentRepository,
            AssignmentFileStorageService fileStorageService) {

        this.service = service;
        this.facultyRepository = facultyRepository;
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.assignmentRepository = assignmentRepository;
        this.fileStorageService = fileStorageService;
    }

    public static class GradeRequest {

        @NotNull(message = "Marks are required")
        @DecimalMin(value = "0.0", message = "Marks cannot be negative")
        private BigDecimal marksObtained;

        @Size(max = 1000, message = "Feedback cannot exceed 1000 characters")
        private String feedback;

        public BigDecimal getMarksObtained() {
            return marksObtained;
        }

        public void setMarksObtained(BigDecimal marksObtained) {
            this.marksObtained = marksObtained;
        }

        public String getFeedback() {
            return feedback;
        }

        public void setFeedback(String feedback) {
            this.feedback = feedback;
        }
    }

    private Long getLoggedInFacultyId(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("Faculty is not authenticated");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        Faculty faculty = facultyRepository.findByUserId(user.getUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Faculty profile not found"));

        return faculty.getFacultyId();
    }

    // GET SUBJECT NAME + SEMESTER + ACADEMIC YEAR
    @GetMapping("/subjects")
    public ResponseEntity<?> getAssignedSubjects(
            Authentication authentication) {

        try {
            Long facultyId = getLoggedInFacultyId(authentication);

            List<Map<String, Object>> subjects = jdbcTemplate.queryForList(
                """
                SELECT DISTINCT
                    sub.subject_id AS subjectId,
                    sub.subject_name AS subjectName,
                    sem.semester_id AS semesterId,
                    sem.semester_number AS semesterNumber,
                    sem.academic_year AS academicYear
                FROM student_enrollments se
                JOIN subjects sub
                    ON sub.subject_id = se.subject_id
                JOIN semesters sem
                    ON sem.semester_id = se.semester_id
                WHERE se.faculty_id = ?
                ORDER BY sem.semester_number, sub.subject_name
                """,
                facultyId
            );

            return ResponseEntity.ok(subjects);

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", e.getMessage()));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // CREATE ASSIGNMENT FOR ASSIGNED SUBJECT
    @PostMapping("/assignments")
    public ResponseEntity<?> createAssignment(
            @RequestBody Assignment assignment,
            Authentication authentication) {

        try {
            Long facultyId = getLoggedInFacultyId(authentication);

            if (assignment.getSubjectId() == null) {
                throw new IllegalArgumentException("Select a subject");
            }

            boolean assigned = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM student_enrollments
                WHERE faculty_id = ?
                  AND subject_id = ?
                """,
                Integer.class,
                facultyId,
                assignment.getSubjectId()
            ) > 0;

            if (!assigned) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of(
                                "message",
                                "You are not assigned to this subject"));
            }

            if (assignment.getAssignmentTitle() == null
                    || assignment.getAssignmentTitle().isBlank()) {
                throw new IllegalArgumentException(
                        "Assignment title is required");
            }

            if (assignment.getMaximumMarks() == null
                    || assignment.getMaximumMarks().signum() <= 0) {
                throw new IllegalArgumentException(
                        "Maximum marks must be greater than zero");
            }

            assignment.setAssignmentTitle(
                    assignment.getAssignmentTitle().trim());

            Assignment saved = assignmentRepository.save(assignment);

            return ResponseEntity.status(HttpStatus.CREATED).body(saved);

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", e.getMessage()));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // GET ASSIGNMENTS FOR LOGGED-IN FACULTY
    @GetMapping("/assignments")
    public ResponseEntity<?> getFacultyAssignments(
            Authentication authentication) {

        try {
            Long facultyId = getLoggedInFacultyId(authentication);

            return ResponseEntity.ok(
                    service.getFacultyAssignments(facultyId));

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // GET SUBMISSIONS FOR ASSIGNMENT
    @GetMapping("/{assignmentId}")
    public ResponseEntity<?> getSubmissions(
            @PathVariable Long assignmentId,
            Authentication authentication) {

        try {
            Long facultyId = getLoggedInFacultyId(authentication);

            return ResponseEntity.ok(
                    service.getSubmissions(facultyId, assignmentId));

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // SAVE GRADE AND FEEDBACK
    @PutMapping("/{submissionId}/grade")
    public ResponseEntity<?> gradeSubmission(
            @PathVariable Long submissionId,
            @Valid @RequestBody GradeRequest request,
            Authentication authentication) {

        try {
            Long facultyId = getLoggedInFacultyId(authentication);

            AssignmentSubmission submission =
                    service.gradeSubmission(
                            facultyId,
                            submissionId,
                            request.getMarksObtained(),
                            request.getFeedback());

            return ResponseEntity.ok(Map.of(
                    "message", "Submission graded successfully",
                    "submissionId", submission.getSubmissionId(),
                    "marksObtained", submission.getMarksObtained(),
                    "status", submission.getStatus()
            ));

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // FACULTY DOWNLOADS STUDENT FILE
    @GetMapping("/submission/{submissionId}/file")
    public ResponseEntity<?> downloadSubmission(
            @PathVariable Long submissionId,
            Authentication authentication) {

        try {
            Long facultyId = getLoggedInFacultyId(authentication);

            AssignmentSubmission submission =
                    service.getSubmissionForFaculty(facultyId, submissionId);

            Path path = fileStorageService.load(
                    submission.getFileStoredName());

            Resource resource = new UrlResource(path.toUri());

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" +
                                    submission.getFileOriginalName() + "\"")
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }
}