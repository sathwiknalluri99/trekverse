
package com.trekverse.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.trekverse.service.FacultyDashboardService;
import com.trekverse.service.RecommendationService;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final FacultyDashboardService facultyDashboardService;

    public RecommendationController(
            RecommendationService recommendationService,
            FacultyDashboardService facultyDashboardService) {

        this.recommendationService = recommendationService;
        this.facultyDashboardService = facultyDashboardService;
    }

    // Existing recommendation endpoint
    @GetMapping("/student/{studentId}")
    public ResponseEntity<Map<String, Object>> getRecommendations(
            @PathVariable Long studentId) {

        return ResponseEntity.ok(
                recommendationService.generateRecommendations(studentId));
    }

    // Faculty can view recommendations only for assigned students
    @PreAuthorize("hasRole('FACULTY')")
    @GetMapping("/faculty/student/{studentId}")
    public ResponseEntity<Map<String, Object>> getFacultyRecommendations(
            @PathVariable Long studentId,
            Authentication authentication) {

        boolean assigned =
                facultyDashboardService.isStudentAssignedToFaculty(
                        authentication.getName(),
                        studentId);

        if (!assigned) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned to this student.");
        }

        return ResponseEntity.ok(
                recommendationService.generateRecommendations(studentId));
    }
}
