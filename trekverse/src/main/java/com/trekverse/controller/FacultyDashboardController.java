
package com.trekverse.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.trekverse.service.FacultyDashboardService;

@RestController
@RequestMapping("/api/faculty-dashboard")
public class FacultyDashboardController {

    private final FacultyDashboardService dashboardService;

    public FacultyDashboardController(
            FacultyDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // =========================================================
    // 1. ADMIN: VIEW A SPECIFIC FACULTY DASHBOARD
    // =========================================================

    @GetMapping("/{facultyId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> getDashboard(
            @PathVariable Long facultyId) {

        return dashboardService.getDashboard(facultyId);
    }

    // =========================================================
    // 2. FACULTY: VIEW OWN DASHBOARD SUMMARY
    // =========================================================

    @GetMapping("/my-summary")
    @PreAuthorize("hasRole('FACULTY')")
    public Map<String, Object> getMyDashboard(
            Authentication authentication) {

        Long facultyId = dashboardService.getFacultyIdByEmail(
                authentication.getName()
        );

        return dashboardService.getDashboard(facultyId);
    }

    // =========================================================
    // 3. FACULTY: VIEW OWN ASSIGNED STUDENTS
    // =========================================================

    @GetMapping("/my-students")
    @PreAuthorize("hasRole('FACULTY')")
    public List<Map<String, Object>> getMyStudents(
            Authentication authentication) {

        return dashboardService.getAssignedStudentsForFaculty(
                authentication.getName()
        );
    }

    // =========================================================
    // 4. FACULTY: VIEW ANALYTICS OF AN ASSIGNED STUDENT
    // =========================================================

    @GetMapping("/my-students/{studentId}/analytics")
    @PreAuthorize("hasRole('FACULTY')")
    public Map<String, Object> getMyStudentAnalytics(
            @PathVariable Long studentId,
            Authentication authentication) {

        return dashboardService.getStudentAnalyticsForFaculty(
                authentication.getName(),
                studentId
        );
    }
}
