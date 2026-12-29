
package com.trekverse.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.trekverse.controller.AdminStudentController.StudentRequest;
import com.trekverse.controller.AdminStudentController.StudentResponse;
import com.trekverse.entity.Student;
import com.trekverse.entity.User;
import com.trekverse.repository.DepartmentRepository;
import com.trekverse.repository.StudentEnrollmentRepository;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;

@Service
public class AdminStudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminStudentService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            StudentEnrollmentRepository enrollmentRepository,
            PasswordEncoder passwordEncoder) {

        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // GET ALL STUDENTS
    @Transactional(readOnly = true)
    public List<StudentResponse> getAllStudents() {

        return studentRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ADD NEW STUDENT
    @Transactional
    public StudentResponse createStudent(StudentRequest request) {

        validate(request, true);

        String email = request.email().trim().toLowerCase();
        String rollNumber = request.rollNumber().trim().toUpperCase();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already registered");
        }

        if (studentRepository.existsByRollNumber(rollNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Roll number already exists");
        }

        // Create login account
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.password()));
        user.setRole("STUDENT");
        user.setActive(true);

        user = userRepository.save(user);

        // Create academic student profile
        Student student = new Student();
        student.setUserId(user.getUserId());
        student.setDepartmentId(request.departmentId());
        student.setRollNumber(rollNumber);
        student.setAdmissionYear(request.admissionYear());
        student.setCurrentSemester(request.currentSemester());

        student = studentRepository.save(student);

        return toResponse(student);
    }

    // UPDATE STUDENT
    @Transactional
    public StudentResponse updateStudent(
            Long studentId,
            StudentRequest request) {

        validate(request, false);

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found"));

        User user = userRepository.findById(student.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student login account not found"));

        String email = request.email().trim().toLowerCase();
        String rollNumber = request.rollNumber().trim().toUpperCase();

        userRepository.findByEmail(email).ifPresent(existing -> {
            if (!existing.getUserId().equals(user.getUserId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Email already belongs to another user");
            }
        });

        studentRepository.findAll().stream()
                .filter(other ->
                        !other.getStudentId().equals(studentId))
                .filter(other ->
                        other.getRollNumber().equalsIgnoreCase(rollNumber))
                .findFirst()
                .ifPresent(other -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Roll number already exists");
                });

        // Update login account
        user.setFullName(request.fullName().trim());
        user.setEmail(email);

        // Update password only if entered
        if (request.password() != null
                && !request.password().isBlank()) {

            user.setPasswordHash(
                    passwordEncoder.encode(request.password()));
        }

        userRepository.save(user);

        // Update academic profile
        student.setDepartmentId(request.departmentId());
        student.setRollNumber(rollNumber);
        student.setAdmissionYear(request.admissionYear());
        student.setCurrentSemester(request.currentSemester());

        student = studentRepository.save(student);

        return toResponse(student);
    }

    // DELETE STUDENT
    @Transactional
    public void deleteStudent(Long studentId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found"));

        // Protect existing academic records
        if (!enrollmentRepository.findByStudentId(studentId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Student has academic enrollments. "
                    + "Deletion is blocked to protect academic records.");
        }

        Long userId = student.getUserId();

        studentRepository.delete(student);
        userRepository.deleteById(userId);
    }

    // VALIDATION
    private void validate(
            StudentRequest request,
            boolean passwordRequired) {

        if (request == null
                || isBlank(request.fullName())
                || isBlank(request.email())
                || isBlank(request.rollNumber())
                || request.departmentId() == null
                || request.admissionYear() == null
                || request.currentSemester() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please fill all required student fields");
        }

        if (!request.email().trim().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a valid email address");
        }

        if (passwordRequired &&
                (request.password() == null
                || request.password().length() < 8)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters");
        }

        if (request.password() != null
                && !request.password().isBlank()
                && request.password().length() < 8) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters");
        }

        if (request.admissionYear() < 2000
                || request.admissionYear() > 2100
                || request.currentSemester() < 1
                || request.currentSemester() > 12) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid admission year or semester");
        }

        if (!departmentRepository.existsById(
                request.departmentId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected department does not exist");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // CONVERT STUDENT TO RESPONSE
    private StudentResponse toResponse(Student student) {

        User user = userRepository.findById(student.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student user account not found"));

        return new StudentResponse(
                student.getStudentId(),
                student.getUserId(),
                user.getFullName(),
                user.getEmail(),
                student.getDepartmentId(),
                student.getRollNumber(),
                student.getAdmissionYear(),
                student.getCurrentSemester());
    }
}
