package com.trekverse.controller;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.trekverse.entity.Assignment;
import com.trekverse.entity.AssignmentSubmission;
import com.trekverse.entity.Student;
import com.trekverse.entity.User;

import com.trekverse.repository.AssignmentSubmissionRepository;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;

import com.trekverse.service.AssignmentFileStorageService;
import com.trekverse.service.AssignmentSubmissionService;

@RestController
@RequestMapping("/api/student/assignments")
@PreAuthorize("hasRole('STUDENT')")
public class AssignmentSubmissionController {

    private final AssignmentSubmissionService submissionService;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final AssignmentFileStorageService fileStorageService;

    public AssignmentSubmissionController(
            AssignmentSubmissionService submissionService,
            StudentRepository studentRepository,
            UserRepository userRepository,
            AssignmentSubmissionRepository submissionRepository,
            AssignmentFileStorageService fileStorageService) {

        this.submissionService = submissionService;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
        this.fileStorageService = fileStorageService;
    }

    private Long getLoggedInStudentId(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("User is not authenticated");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        Student student = studentRepository.findByUserId(user.getUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Student profile not found"));

        return student.getStudentId();
    }

    // GET AVAILABLE ASSIGNMENTS
    @GetMapping("/available")
    public ResponseEntity<?> getAvailableAssignments(
            Authentication authentication) {

        try {
            Long studentId = getLoggedInStudentId(authentication);

            List<Assignment> assignments =
                    submissionService.getAvailableAssignments(studentId);

            return ResponseEntity.ok(assignments);

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // UPLOAD ASSIGNMENT FILE
    @PostMapping(
        value = "/{assignmentId}/submit",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> submitAssignment(
            @PathVariable Long assignmentId,
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {

        try {
            Long studentId = getLoggedInStudentId(authentication);

            AssignmentSubmission submission =
                    submissionService.submitAssignment(
                            studentId,
                            assignmentId,
                            file);

            return ResponseEntity.ok(Map.of(
                    "message", "Assignment file uploaded successfully",
                    "submissionId", submission.getSubmissionId(),
                    "assignmentId", submission.getAssignmentId(),
                    "fileOriginalName", submission.getFileOriginalName(),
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

    // GET STUDENT SUBMISSION HISTORY
    @GetMapping("/my-submissions")
    public ResponseEntity<?> getMySubmissions(
            Authentication authentication) {

        try {
            Long studentId = getLoggedInStudentId(authentication);

            return ResponseEntity.ok(
                    submissionRepository.findByStudentId(studentId));

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // GET COMPLETION ANALYTICS
    @GetMapping("/completion")
    public ResponseEntity<?> getCompletionAnalytics(
            Authentication authentication) {

        try {
            Long studentId = getLoggedInStudentId(authentication);

            return ResponseEntity.ok(Map.of(
                    "totalSubmissionRecords",
                    submissionService.getTotalSubmissions(studentId),

                    "completedAssignments",
                    submissionService.getCompletedAssignments(studentId),

                    "pendingAssignments",
                    submissionService.getPendingAssignments(studentId),

                    "completionPercentage",
                    submissionService.getCompletionPercentage(studentId)
            ));

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // STUDENT DOWNLOADS THEIR OWN SUBMITTED FILE
    @GetMapping("/submission/{submissionId}/file")
    public ResponseEntity<?> downloadMyFile(
            @PathVariable Long submissionId,
            Authentication authentication) {

        try {
            Long studentId = getLoggedInStudentId(authentication);

            AssignmentSubmission submission =
                    submissionRepository.findById(submissionId)
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Submission not found"));

            if (!studentId.equals(submission.getStudentId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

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