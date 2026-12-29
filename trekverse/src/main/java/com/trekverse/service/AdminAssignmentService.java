
package com.trekverse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Faculty;
import com.trekverse.entity.StudentEnrollment;
import com.trekverse.repository.FacultyRepository;
import com.trekverse.repository.StudentEnrollmentRepository;

@Service
public class AdminAssignmentService {

    private final FacultyRepository facultyRepository;
    private final StudentEnrollmentRepository enrollmentRepository;

    public AdminAssignmentService(
            FacultyRepository facultyRepository,
            StudentEnrollmentRepository enrollmentRepository) {

        this.facultyRepository = facultyRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    // Assign faculty to a student enrollment
    @Transactional
    public StudentEnrollment assignFaculty(
            Long enrollmentId, Long facultyId) {

        Faculty faculty = facultyRepository.findById(facultyId)
                .orElseThrow(() ->
                        new RuntimeException("Faculty not found"));

        StudentEnrollment enrollment = enrollmentRepository
                .findById(enrollmentId)
                .orElseThrow(() ->
                        new RuntimeException("Student enrollment not found"));

        if (!faculty.getDepartmentId().equals(
                getStudentDepartmentId(enrollment.getStudentId()))) {
            throw new RuntimeException(
                    "Faculty and student must belong to the same department");
        }

        enrollment.setFacultyId(facultyId);

        return enrollmentRepository.save(enrollment);
    }

    // Get all enrollments assigned to a faculty member
    public List<StudentEnrollment> getFacultyAssignments(
            Long facultyId) {

        facultyRepository.findById(facultyId)
                .orElseThrow(() ->
                        new RuntimeException("Faculty not found"));

        return enrollmentRepository.findByFacultyId(facultyId);
    }

    // Remove faculty assignment
    @Transactional
    public StudentEnrollment removeFacultyAssignment(
            Long enrollmentId) {

        StudentEnrollment enrollment = enrollmentRepository
                .findById(enrollmentId)
                .orElseThrow(() ->
                        new RuntimeException("Student enrollment not found"));

        enrollment.setFacultyId(null);

        return enrollmentRepository.save(enrollment);
    }

    private Long getStudentDepartmentId(Long studentId) {
        return enrollmentRepository.findStudentDepartmentId(studentId);
    }
}
