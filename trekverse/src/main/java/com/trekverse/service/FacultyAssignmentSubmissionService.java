
package com.trekverse.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.*;
import com.trekverse.repository.*;

@Service
public class FacultyAssignmentSubmissionService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final StudentEnrollmentRepository enrollmentRepository;

    public FacultyAssignmentSubmissionService(
            AssignmentRepository assignmentRepository,
            AssignmentSubmissionRepository submissionRepository,
            StudentEnrollmentRepository enrollmentRepository) {

        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    // =====================================================
    // GET ASSIGNMENTS FOR LOGGED-IN FACULTY
    // =====================================================

    @Transactional(readOnly = true)
    public List<Assignment> getFacultyAssignments(Long facultyId) {

        validateFaculty(facultyId);

        List<Long> subjectIds = enrollmentRepository
                .findByFacultyId(facultyId)
                .stream()
                .map(StudentEnrollment::getSubjectId)
                .distinct()
                .toList();

        return subjectIds.stream()
                .flatMap(id ->
                        assignmentRepository.findBySubjectId(id).stream())
                .distinct()
                .sorted(Comparator.comparing(
                        Assignment::getDueDate,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    // =====================================================
    // GET SUBMISSIONS FOR A PARTICULAR ASSIGNMENT
    // =====================================================

    @Transactional(readOnly = true)
    public List<AssignmentSubmission> getSubmissions(
            Long facultyId,
            Long assignmentId) {

        validateFaculty(facultyId);

        Assignment assignment = getAssignment(assignmentId);

        List<Long> studentIds = enrollmentRepository
                .findByFacultyId(facultyId)
                .stream()
                .filter(e ->
                        assignment.getSubjectId().equals(e.getSubjectId()))
                .map(StudentEnrollment::getStudentId)
                .distinct()
                .toList();

        if (studentIds.isEmpty()) {
            return List.of();
        }

        return submissionRepository.findByAssignmentId(assignmentId)
                .stream()
                .filter(s -> studentIds.contains(s.getStudentId()))
                .toList();
    }

    // =====================================================
    // GRADE STUDENT SUBMISSION
    // =====================================================

    @Transactional
    public AssignmentSubmission gradeSubmission(
            Long facultyId,
            Long submissionId,
            BigDecimal marks,
            String feedback) {

        validateFaculty(facultyId);

        if (submissionId == null || submissionId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid submission ID");
        }

        if (marks == null || marks.signum() < 0) {
            throw new IllegalArgumentException("Invalid marks");
        }

        if (feedback != null && feedback.length() > 1000) {
            throw new IllegalArgumentException("Feedback too long");
        }

        AssignmentSubmission submission =
                submissionRepository.findById(submissionId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Submission not found"));

        Assignment assignment =
                getAssignment(submission.getAssignmentId());

        if (assignment.getMaximumMarks() == null
                || marks.compareTo(assignment.getMaximumMarks()) > 0) {

            throw new IllegalArgumentException(
                    "Marks exceed assignment maximum marks");
        }

        boolean allowed = enrollmentRepository
                .findByFacultyId(facultyId)
                .stream()
                .anyMatch(e ->
                        e.getStudentId().equals(submission.getStudentId())
                        && e.getSubjectId().equals(assignment.getSubjectId()));

        if (!allowed) {
            throw new IllegalArgumentException(
                    "You are not authorized to grade this submission");
        }

        if (submission.getSubmissionDate() == null) {
            throw new IllegalArgumentException(
                    "Student has not submitted this assignment");
        }

        submission.setMarksObtained(marks);
        submission.setFeedback(feedback);
        submission.setStatus("GRADED");

        return submissionRepository.save(submission);
    }

    // =====================================================
    // GET SUBMISSION FOR FACULTY FILE DOWNLOAD
    // =====================================================

    @Transactional(readOnly = true)
    public AssignmentSubmission getSubmissionForFaculty(
            Long facultyId,
            Long submissionId) {

        validateFaculty(facultyId);

        if (submissionId == null || submissionId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid submission ID");
        }

        AssignmentSubmission submission =
                submissionRepository.findById(submissionId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Submission not found"));

        Assignment assignment =
                getAssignment(submission.getAssignmentId());

        boolean allowed = enrollmentRepository
                .findByFacultyId(facultyId)
                .stream()
                .anyMatch(e ->
                        e.getStudentId().equals(submission.getStudentId())
                        && e.getSubjectId().equals(assignment.getSubjectId()));

        if (!allowed) {
            throw new IllegalArgumentException(
                    "You are not authorized to access this submission");
        }

        if (submission.getFileStoredName() == null
                || submission.getFileStoredName().isBlank()) {

            throw new IllegalArgumentException(
                    "No file uploaded for this submission");
        }

        return submission;
    }

    // =====================================================
    // HELPER: GET ASSIGNMENT
    // =====================================================

    private Assignment getAssignment(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid assignment ID");
        }

        return assignmentRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Assignment not found"));
    }

    // =====================================================
    // HELPER: VALIDATE FACULTY
    // =====================================================

    private void validateFaculty(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid faculty ID");
        }
    }
}
