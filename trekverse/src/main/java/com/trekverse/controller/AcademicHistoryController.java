
package com.trekverse.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.trekverse.dto.AcademicHistoryDTO;
import com.trekverse.entity.Faculty;
import com.trekverse.entity.Student;
import com.trekverse.entity.User;
import com.trekverse.repository.FacultyRepository;
import com.trekverse.repository.StudentEnrollmentRepository;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;
import com.trekverse.service.AcademicHistoryService;

@RestController
@RequestMapping("/api/academic-history")
public class AcademicHistoryController {

    private final AcademicHistoryService academicHistoryService;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final FacultyRepository facultyRepository;
    private final StudentEnrollmentRepository enrollmentRepository;

    public AcademicHistoryController(
            AcademicHistoryService academicHistoryService,
            StudentRepository studentRepository,
            UserRepository userRepository,
            FacultyRepository facultyRepository,
            StudentEnrollmentRepository enrollmentRepository) {

        this.academicHistoryService = academicHistoryService;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.facultyRepository = facultyRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    // STUDENT: VIEW OWN ACADEMIC HISTORY
    @GetMapping("/my-history")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<AcademicHistoryDTO> getMyAcademicHistory(
            Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found."));

        Student student = studentRepository.findByUserId(user.getUserId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Student profile not found."));

        AcademicHistoryDTO history =
                academicHistoryService.getAcademicHistory(
                        student.getStudentId());

        return ResponseEntity.ok(history);
    }

    // ADMIN OR ASSIGNED FACULTY: VIEW STUDENT ACADEMIC HISTORY
    @GetMapping("/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<AcademicHistoryDTO> getStudentAcademicHistory(
            @PathVariable Long studentId,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);

        // ADMIN CAN VIEW ANY STUDENT
        if (!isAdmin) {

            User user = userRepository.findByEmail(authentication.getName())
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "User not found."));

            Faculty faculty = facultyRepository.findByUserId(user.getUserId())
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.FORBIDDEN,
                                    "Faculty profile not found."));

            // CHECK WHETHER STUDENT IS ASSIGNED TO THIS FACULTY
            boolean assigned = enrollmentRepository
                    .existsByFacultyIdAndStudentId(
                            faculty.getFacultyId(),
                            studentId);

            if (!assigned) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not authorized to view this student's academic history.");
            }
        }

        AcademicHistoryDTO history =
                academicHistoryService.getAcademicHistory(studentId);

        return ResponseEntity.ok(history);
    }
}
