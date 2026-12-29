package com.trekverse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.AssignmentSubmission;

@Repository
public interface AssignmentSubmissionRepository
        extends JpaRepository<AssignmentSubmission, Long> {

    List<AssignmentSubmission> findByStudentId(Long studentId);

    Optional<AssignmentSubmission> findByStudentIdAndAssignmentId(
            Long studentId,
            Long assignmentId);

    List<AssignmentSubmission> findByAssignmentId(Long assignmentId);

    long countByStudentId(Long studentId);

    long countByStudentIdAndStatus(
            Long studentId,
            String status);

    boolean existsByStudentIdAndAssignmentId(
            Long studentId,
            Long assignmentId);
}