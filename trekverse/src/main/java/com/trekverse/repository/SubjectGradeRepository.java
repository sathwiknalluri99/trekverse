package com.trekverse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.SubjectGrade;

@Repository
public interface SubjectGradeRepository
        extends JpaRepository<SubjectGrade, Long> {

    // Check whether a grade already exists for an enrollment
    boolean existsByEnrollmentId(Long enrollmentId);

    // Find a grade using enrollment ID
    Optional<SubjectGrade> findByEnrollmentId(Long enrollmentId);

    // Get grades for multiple enrollments
    List<SubjectGrade> findByEnrollmentIdIn(
            List<Long> enrollmentIds
    );
}