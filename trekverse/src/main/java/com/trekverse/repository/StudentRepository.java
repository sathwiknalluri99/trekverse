package com.trekverse.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.Student;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsByRollNumber(String rollNumber);

    boolean existsByRollNumberAndStudentIdNot(
            String rollNumber,
            Long studentId
    );

    boolean existsByUserId(Long userId);

    Optional<Student> findByUserId(Long userId);
}