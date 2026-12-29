package com.trekverse.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.StudentAcademicBaseline;

@Repository
public interface StudentAcademicBaselineRepository
        extends JpaRepository<StudentAcademicBaseline, Long> {

    // Find previous academic information for a student
    Optional<StudentAcademicBaseline> findByStudentId(
            Long studentId
    );

    // Check whether previous academic information exists
    boolean existsByStudentId(Long studentId);
}