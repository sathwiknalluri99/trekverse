package com.trekverse.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.trekverse.entity.Assignment;
import com.trekverse.entity.AssignmentSubmission;
import com.trekverse.entity.StudentEnrollment;
import com.trekverse.repository.AssignmentRepository;
import com.trekverse.repository.AssignmentSubmissionRepository;
import com.trekverse.repository.StudentEnrollmentRepository;

@Service
public class AssignmentSubmissionService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final AssignmentFileStorageService fileStorageService;

    public AssignmentSubmissionService(
            AssignmentRepository assignmentRepository,
            AssignmentSubmissionRepository submissionRepository,
            StudentEnrollmentRepository enrollmentRepository,
            AssignmentFileStorageService fileStorageService) {

        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.fileStorageService = fileStorageService;
    }

    // STUDENT UPLOADS ASSIGNMENT FILE
    @Transactional
    public AssignmentSubmission submitAssignment(
            Long studentId,
            Long assignmentId,
            MultipartFile file) {

        validateStudentId(studentId);

        if (assignmentId == null || assignmentId <= 0) {
            throw new IllegalArgumentException("Invalid assignment ID");
        }

        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Assignment not found"));

        boolean enrolled = enrollmentRepository.findByStudentId(studentId)
                .stream()
                .anyMatch(enrollment ->
                        assignment.getSubjectId().equals(
                                enrollment.getSubjectId()));

        if (!enrolled) {
            throw new IllegalArgumentException(
                    "You are not enrolled in this assignment's subject");
        }

        AssignmentSubmission submission =
                submissionRepository.findByStudentIdAndAssignmentId(
                        studentId, assignmentId)
                        .orElseGet(AssignmentSubmission::new);

        boolean existing =
                submission.getSubmissionId() != null;

        if (existing && "GRADED".equalsIgnoreCase(submission.getStatus())) {
            throw new IllegalArgumentException(
                    "This assignment has already been graded");
        }

        // Store file first; only update database metadata after storage succeeds.
        AssignmentFileStorageService.StoredFile stored =
                fileStorageService.store(file);

        String oldFile = submission.getFileStoredName();

        submission.setStudentId(studentId);
        submission.setAssignmentId(assignmentId);
        submission.setSubmissionDate(LocalDateTime.now());

        submission.setStatus(
                assignment.getDueDate() != null
                        && LocalDate.now().isAfter(assignment.getDueDate())
                        ? "LATE" : "SUBMITTED");

        submission.setFileStoredName(stored.storedName());
        submission.setFileOriginalName(stored.originalName());
        submission.setFileContentType(stored.contentType());
        submission.setFileSize(stored.size());

        AssignmentSubmission saved = submissionRepository.save(submission);

        if (oldFile != null && !oldFile.equals(stored.storedName())) {
            fileStorageService.delete(oldFile);
        }

        return saved;
    }

    // GET ASSIGNMENTS AVAILABLE TO STUDENT
    @Transactional(readOnly = true)
    public List<Assignment> getAvailableAssignments(Long studentId) {

        validateStudentId(studentId);

        List<Long> subjectIds = enrollmentRepository.findByStudentId(studentId)
                .stream()
                .map(StudentEnrollment::getSubjectId)
                .distinct()
                .toList();

        return subjectIds.stream()
                .flatMap(subjectId ->
                        assignmentRepository.findBySubjectId(subjectId).stream())
                .distinct()
                .toList();
    }

    // GET TOTAL ASSIGNMENTS AVAILABLE TO STUDENT
    @Transactional(readOnly = true)
    public long getTotalAssignments(Long studentId) {

        return getAvailableAssignments(studentId).size();
    }

    // KEEP EXISTING COMPATIBILITY METHOD
    @Transactional(readOnly = true)
    public long getTotalSubmissions(Long studentId) {

        return getTotalAssignments(studentId);
    }

    // COUNT ACTUALLY SUBMITTED ASSIGNMENTS
    @Transactional(readOnly = true)
    public long getCompletedAssignments(Long studentId) {

        validateStudentId(studentId);

        return submissionRepository.findByStudentId(studentId)
                .stream()
                .filter(submission ->
                        "SUBMITTED".equalsIgnoreCase(submission.getStatus())
                        || "LATE".equalsIgnoreCase(submission.getStatus())
                        || "GRADED".equalsIgnoreCase(submission.getStatus()))
                .count();
    }

    @Transactional(readOnly = true)
    public long getPendingAssignments(Long studentId) {

        return Math.max(
                0,
                getTotalAssignments(studentId)
                        - getCompletedAssignments(studentId));
    }

    @Transactional(readOnly = true)
    public double getCompletionPercentage(Long studentId) {

        long total = getTotalAssignments(studentId);

        if (total == 0) {
            return 0.0;
        }

        return Math.round(
                getCompletedAssignments(studentId) * 10000.0 / total) / 100.0;
    }

    private void validateStudentId(Long studentId) {

        if (studentId == null || studentId <= 0) {
            throw new IllegalArgumentException("Invalid student ID");
        }
    }
}