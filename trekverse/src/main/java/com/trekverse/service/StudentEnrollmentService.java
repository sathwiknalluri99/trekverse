
package com.trekverse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Faculty;
import com.trekverse.entity.Semester;
import com.trekverse.entity.Student;
import com.trekverse.entity.StudentEnrollment;
import com.trekverse.entity.Subject;
import com.trekverse.repository.FacultyRepository;
import com.trekverse.repository.SemesterRepository;
import com.trekverse.repository.StudentEnrollmentRepository;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.SubjectRepository;

@Service
public class StudentEnrollmentService {

    private final StudentEnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final SemesterRepository semesterRepository;
    private final FacultyRepository facultyRepository;

    public StudentEnrollmentService(
            StudentEnrollmentRepository enrollmentRepository,
            StudentRepository studentRepository,
            SubjectRepository subjectRepository,
            SemesterRepository semesterRepository,
            FacultyRepository facultyRepository) {

        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.semesterRepository = semesterRepository;
        this.facultyRepository = facultyRepository;
    }

    // CREATE: Add student enrollment
    @Transactional
    public StudentEnrollment saveEnrollment(
            StudentEnrollment enrollment) {

        validateEnrollment(enrollment);

        validateRelatedRecords(enrollment);

        boolean exists =
                enrollmentRepository
                .existsByStudentIdAndSubjectIdAndSemesterId(
                        enrollment.getStudentId(),
                        enrollment.getSubjectId(),
                        enrollment.getSemesterId());

        if (exists) {
            throw new IllegalArgumentException(
                    "Student is already enrolled in this subject and semester.");
        }

        return enrollmentRepository.save(enrollment);
    }

    // READ: Get all enrollments
    @Transactional(readOnly = true)
    public List<StudentEnrollment> getAllEnrollments() {
        return enrollmentRepository.findAll();
    }

    // READ: Get enrollment by ID
    @Transactional(readOnly = true)
    public StudentEnrollment getEnrollmentById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid enrollment ID.");
        }

        return enrollmentRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Enrollment not found with ID: " + id));
    }

    // READ: Get enrollments by student
    @Transactional(readOnly = true)
    public List<StudentEnrollment> getEnrollmentsByStudent(
            Long studentId) {

        if (studentId == null || studentId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid student ID.");
        }

        return enrollmentRepository.findByStudentId(studentId);
    }

    // READ: Get enrollments by subject
    @Transactional(readOnly = true)
    public List<StudentEnrollment> getEnrollmentsBySubject(
            Long subjectId) {

        if (subjectId == null || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid subject ID.");
        }

        return enrollmentRepository.findBySubjectId(subjectId);
    }

    // READ: Get enrollments by semester
    @Transactional(readOnly = true)
    public List<StudentEnrollment> getEnrollmentsBySemester(
            Long semesterId) {

        if (semesterId == null || semesterId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid semester ID.");
        }

        return enrollmentRepository.findBySemesterId(semesterId);
    }

    // READ: Get enrollments by faculty
    @Transactional(readOnly = true)
    public List<StudentEnrollment> getEnrollmentsByFaculty(
            Long facultyId) {

        if (facultyId == null || facultyId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid faculty ID.");
        }

        return enrollmentRepository.findByFacultyId(facultyId);
    }

    // UPDATE: Update enrollment
    @Transactional
    public StudentEnrollment updateEnrollment(
            Long id,
            StudentEnrollment updatedEnrollment) {

        validateEnrollment(updatedEnrollment);

        StudentEnrollment existingEnrollment =
                getEnrollmentById(id);

        validateRelatedRecords(updatedEnrollment);

        boolean duplicate =
                enrollmentRepository
                .existsByStudentIdAndSubjectIdAndSemesterIdAndEnrollmentIdNot(
                        updatedEnrollment.getStudentId(),
                        updatedEnrollment.getSubjectId(),
                        updatedEnrollment.getSemesterId(),
                        id);

        if (duplicate) {
            throw new IllegalArgumentException(
                    "Student is already enrolled in this subject and semester.");
        }

        existingEnrollment.setStudentId(
                updatedEnrollment.getStudentId());

        existingEnrollment.setSubjectId(
                updatedEnrollment.getSubjectId());

        existingEnrollment.setSemesterId(
                updatedEnrollment.getSemesterId());

        existingEnrollment.setFacultyId(
                updatedEnrollment.getFacultyId());

        return enrollmentRepository.save(existingEnrollment);
    }

    // DELETE: Delete enrollment
    @Transactional
    public void deleteEnrollment(Long id) {

        StudentEnrollment enrollment = getEnrollmentById(id);

        enrollmentRepository.delete(enrollment);
    }

    // Validate required enrollment details
    private void validateEnrollment(StudentEnrollment enrollment) {

        if (enrollment == null) {
            throw new IllegalArgumentException(
                    "Enrollment details are required.");
        }

        if (enrollment.getStudentId() == null
                || enrollment.getStudentId() <= 0) {

            throw new IllegalArgumentException(
                    "Valid student ID is required.");
        }

        if (enrollment.getSubjectId() == null
                || enrollment.getSubjectId() <= 0) {

            throw new IllegalArgumentException(
                    "Valid subject ID is required.");
        }

        if (enrollment.getSemesterId() == null
                || enrollment.getSemesterId() <= 0) {

            throw new IllegalArgumentException(
                    "Valid semester ID is required.");
        }

        if (enrollment.getFacultyId() != null
                && enrollment.getFacultyId() <= 0) {

            throw new IllegalArgumentException(
                    "Faculty ID must be a positive number.");
        }
    }

    // Validate referenced database records
    private void validateRelatedRecords(
            StudentEnrollment enrollment) {

        Student student = studentRepository.findById(
                enrollment.getStudentId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Student not found."));

        Subject subject = subjectRepository.findById(
                enrollment.getSubjectId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Subject not found."));

        Semester semester = semesterRepository.findById(
                enrollment.getSemesterId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Semester not found."));

        // Faculty assignment is optional.
        if (enrollment.getFacultyId() != null) {

            Faculty faculty = facultyRepository.findById(
                    enrollment.getFacultyId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Faculty not found."));
        }
    }
}
