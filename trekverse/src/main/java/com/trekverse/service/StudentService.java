
package com.trekverse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Department;
import com.trekverse.entity.Student;
import com.trekverse.entity.User;
import com.trekverse.repository.DepartmentRepository;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;

    public StudentService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository) {

        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
    }

    // CREATE: Add a new student
    @Transactional
    public Student saveStudent(Student student) {

        validateStudent(student);

        String rollNumber = student.getRollNumber().trim();

        if (studentRepository.existsByRollNumber(rollNumber)) {
            throw new IllegalArgumentException(
                    "Roll number already exists.");
        }

        validateStudentUser(student.getUserId());
        validateDepartment(student.getDepartmentId());

        if (studentRepository.existsByUserId(student.getUserId())) {
            throw new IllegalArgumentException(
                    "Student profile already exists for this user.");
        }

        student.setRollNumber(rollNumber);

        return studentRepository.save(student);
    }

    // READ: Get all students
    @Transactional(readOnly = true)
    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    // READ: Get student by ID
    @Transactional(readOnly = true)
    public Student getStudentById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid student ID.");
        }

        return studentRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Student not found with ID: " + id));
    }

    // UPDATE: Update student details
    @Transactional
    public Student updateStudent(Long id, Student updatedStudent) {

        validateStudent(updatedStudent);

        Student existingStudent = getStudentById(id);

        if (!existingStudent.getUserId().equals(
                updatedStudent.getUserId())) {

            throw new IllegalArgumentException(
                    "The linked user account cannot be changed.");
        }

        String newRollNumber = updatedStudent.getRollNumber().trim();

        if (studentRepository.existsByRollNumberAndStudentIdNot(
                newRollNumber, id)) {

            throw new IllegalArgumentException(
                    "Roll number already exists.");
        }

        validateDepartment(updatedStudent.getDepartmentId());

        existingStudent.setDepartmentId(
                updatedStudent.getDepartmentId());

        existingStudent.setRollNumber(newRollNumber);

        existingStudent.setAdmissionYear(
                updatedStudent.getAdmissionYear());

        existingStudent.setCurrentSemester(
                updatedStudent.getCurrentSemester());

        return studentRepository.save(existingStudent);
    }

    // DELETE: Delete student
    @Transactional
    public void deleteStudent(Long id) {

        Student student = getStudentById(id);

        studentRepository.delete(student);
    }

    // Validate student information
    private void validateStudent(Student student) {

        if (student == null) {
            throw new IllegalArgumentException(
                    "Student details are required.");
        }

        if (student.getUserId() == null || student.getUserId() <= 0) {
            throw new IllegalArgumentException(
                    "Valid user ID is required.");
        }

        if (student.getDepartmentId() == null
                || student.getDepartmentId() <= 0) {

            throw new IllegalArgumentException(
                    "Valid department ID is required.");
        }

        if (student.getRollNumber() == null
                || student.getRollNumber().isBlank()) {

            throw new IllegalArgumentException(
                    "Roll number is required.");
        }

        if (student.getRollNumber().trim().length() > 30) {
            throw new IllegalArgumentException(
                    "Roll number cannot exceed 30 characters.");
        }

        if (student.getAdmissionYear() == null
                || student.getAdmissionYear() <= 0) {

            throw new IllegalArgumentException(
                    "Valid admission year is required.");
        }

        if (student.getCurrentSemester() == null
                || student.getCurrentSemester() < 1
                || student.getCurrentSemester() > 12) {

            throw new IllegalArgumentException(
                    "Current semester must be between 1 and 12.");
        }
    }

    // Validate linked user account
    private void validateStudentUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Linked user account not found."));

        if (!"STUDENT".equalsIgnoreCase(user.getRole())) {
            throw new IllegalArgumentException(
                    "The linked user must have the STUDENT role.");
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException(
                    "The linked user account is inactive.");
        }
    }

    // Validate department exists
    private void validateDepartment(Long departmentId) {

        Department department = departmentRepository.findById(
                departmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Department not found with ID: "
                                        + departmentId));
    }
}
