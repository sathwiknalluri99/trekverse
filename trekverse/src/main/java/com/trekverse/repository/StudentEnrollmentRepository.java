package com.trekverse.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.StudentEnrollment;

@Repository
public interface StudentEnrollmentRepository
        extends JpaRepository<StudentEnrollment, Long> {

    // Get enrollments belonging to a student
    List<StudentEnrollment> findByStudentId(Long studentId);

    // Get enrollments belonging to a subject
    List<StudentEnrollment> findBySubjectId(Long subjectId);

    // Get enrollments belonging to a semester
    List<StudentEnrollment> findBySemesterId(Long semesterId);

    // Get enrollments assigned to a faculty member
    List<StudentEnrollment> findByFacultyId(Long facultyId);

    // Check duplicate student-subject-semester enrollment
    boolean existsByStudentIdAndSubjectIdAndSemesterId(
            Long studentId,
            Long subjectId,
            Long semesterId
    );

    // Check duplicate enrollment while excluding current enrollment
    boolean existsByStudentIdAndSubjectIdAndSemesterIdAndEnrollmentIdNot(
            Long studentId,
            Long subjectId,
            Long semesterId,
            Long enrollmentId
    );

    // Check whether faculty is assigned to a student
    boolean existsByFacultyIdAndStudentId(
            Long facultyId,
            Long studentId
    );

    // Find the department ID of a student
    @Query("""
        SELECT s.departmentId
        FROM Student s
        WHERE s.studentId = :studentId
        """)
    Long findStudentDepartmentId(
            @Param("studentId") Long studentId
    );
}