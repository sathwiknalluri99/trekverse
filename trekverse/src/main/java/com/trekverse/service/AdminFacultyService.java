
package com.trekverse.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.trekverse.entity.Faculty;
import com.trekverse.entity.User;
import com.trekverse.repository.FacultyRepository;
import com.trekverse.repository.StudentEnrollmentRepository;
import com.trekverse.repository.UserRepository;

@Service
public class AdminFacultyService {

    private final FacultyRepository facultyRepository;
    private final UserRepository userRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminFacultyService(
            FacultyRepository facultyRepository,
            UserRepository userRepository,
            StudentEnrollmentRepository enrollmentRepository,
            PasswordEncoder passwordEncoder) {

        this.facultyRepository = facultyRepository;
        this.userRepository = userRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // GET ALL FACULTY
    @Transactional(readOnly = true)
    public List<FacultyResponse> getAll() {

        return facultyRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // UPDATE FACULTY
    @Transactional
    public FacultyResponse update(
            Long facultyId,
            FacultyRequest request) {

        validate(request);

        Faculty faculty = facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Faculty not found"));

        User user = userRepository.findById(faculty.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Faculty login account not found"));

        String email = request.email().trim().toLowerCase();

        userRepository.findByEmail(email).ifPresent(existing -> {
            if (!existing.getUserId().equals(user.getUserId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Email already belongs to another account");
            }
        });

        facultyRepository.findByEmployeeCode(
                request.employeeCode().trim()).ifPresent(existing -> {
            if (!existing.getFacultyId().equals(facultyId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Employee code already exists");
            }
        });

        user.setFullName(request.fullName().trim());
        user.setEmail(email);

        if (request.password() != null
                && !request.password().isBlank()) {

            user.setPasswordHash(
                    passwordEncoder.encode(request.password()));
        }

        userRepository.save(user);

        faculty.setDepartmentId(request.departmentId());
        faculty.setEmployeeCode(request.employeeCode().trim());

        return toResponse(facultyRepository.save(faculty));
    }

    // DELETE FACULTY
    @Transactional
    public void delete(Long facultyId) {

        Faculty faculty = facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Faculty not found"));

        if (!enrollmentRepository.findByFacultyId(facultyId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Faculty is assigned to student enrollments. "
                    + "Remove those assignments before deletion.");
        }

        Long userId = faculty.getUserId();

        facultyRepository.delete(faculty);
        userRepository.deleteById(userId);
    }

    // VALIDATION
    private void validate(FacultyRequest request) {

        if (request == null
                || blank(request.fullName())
                || blank(request.email())
                || blank(request.employeeCode())
                || request.departmentId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Fill in all required faculty fields");
        }

        if (!request.email().trim().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a valid email address");
        }

        if (request.password() != null
                && !request.password().isBlank()
                && request.password().length() < 8) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters");
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    // RESPONSE MAPPING
    private FacultyResponse toResponse(Faculty faculty) {

        User user = userRepository.findById(faculty.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Faculty user not found"));

        return new FacultyResponse(
                faculty.getFacultyId(),
                faculty.getUserId(),
                user.getFullName(),
                user.getEmail(),
                faculty.getEmployeeCode(),
                faculty.getDepartmentId());
    }

    public record FacultyRequest(
            String fullName,
            String email,
            String password,
            String employeeCode,
            Long departmentId) {
    }

    public record FacultyResponse(
            Long facultyId,
            Long userId,
            String fullName,
            String email,
            String employeeCode,
            Long departmentId) {
    }
}
