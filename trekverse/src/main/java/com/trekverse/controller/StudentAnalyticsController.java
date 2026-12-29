
package com.trekverse.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Student;
import com.trekverse.entity.User;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;
import com.trekverse.service.StudentAnalyticsService;

@RestController
@RequestMapping("/api/analytics")
public class StudentAnalyticsController {

    private final StudentAnalyticsService analyticsService;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public StudentAnalyticsController(
            StudentAnalyticsService analyticsService,
            StudentRepository studentRepository,
            UserRepository userRepository) {
        this.analyticsService = analyticsService;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    // STUDENT: VIEW OWN ANALYTICS
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String, Object>> getMyAnalytics(
            Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Logged-in user not found"));

        Student student = studentRepository.findByUserId(user.getUserId())
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Student profile not found"));

        return ResponseEntity.ok(
                analyticsService.getStudentAnalytics(student.getStudentId()));
    }

    // ADMIN / FACULTY: VIEW A SPECIFIC STUDENT
    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<Map<String, Object>> getStudentAnalytics(
            @PathVariable Long studentId) {

        return ResponseEntity.ok(
                analyticsService.getStudentAnalytics(studentId));
    }

    // ADMIN / FACULTY: VIEW SEMESTER ANALYTICS
    @GetMapping("/student/{studentId}/semester/{semesterId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<Map<String, Object>> getSemesterAnalytics(
            @PathVariable Long studentId,
            @PathVariable Long semesterId) {

        return ResponseEntity.ok(
                analyticsService.getStudentAnalytics(studentId, semesterId));
    }
}
