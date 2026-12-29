package com.trekverse.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.*;
import com.trekverse.repository.*;
import com.trekverse.service.AssignmentService;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentService service;
    private final UserRepository userRepository;
    private final FacultyRepository facultyRepository;
    private final StudentEnrollmentRepository enrollmentRepository;

    public AssignmentController(
            AssignmentService service,
            UserRepository userRepository,
            FacultyRepository facultyRepository,
            StudentEnrollmentRepository enrollmentRepository) {
        this.service = service;
        this.userRepository = userRepository;
        this.facultyRepository = facultyRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<?> create(
            @RequestBody Assignment assignment,
            Authentication auth) {
        try {
            if (auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_FACULTY"))) {

                User user = userRepository.findByEmail(auth.getName())
                        .orElseThrow(() ->
                                new IllegalArgumentException("User not found"));

                Faculty faculty = facultyRepository.findByUserId(user.getUserId())
                        .orElseThrow(() ->
                                new IllegalArgumentException("Faculty not found"));

                boolean assigned = enrollmentRepository
                        .findByFacultyId(faculty.getFacultyId())
                        .stream()
                        .anyMatch(e -> e.getSubjectId()
                                .equals(assignment.getSubjectId()));

                if (!assigned) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(Map.of("message",
                                    "You are not assigned to this subject"));
                }
            }

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(service.saveAssignment(assignment));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Assignment> all() {
        return service.getAllAssignments();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public Assignment one(@PathVariable Long id) {
        return service.getAssignmentById(id);
    }

    @GetMapping("/subject/{subjectId}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<Assignment> bySubject(@PathVariable Long subjectId) {
        return service.getAssignmentsBySubject(subjectId);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Assignment update(
            @PathVariable Long id,
            @RequestBody Assignment assignment) {
        return service.updateAssignment(id, assignment);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteAssignment(id);
    }
}