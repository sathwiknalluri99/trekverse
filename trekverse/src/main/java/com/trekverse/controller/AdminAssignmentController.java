package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.StudentEnrollment;
import com.trekverse.service.AdminAssignmentService;

@RestController
@RequestMapping("/api/admin/assignments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAssignmentController {

    private final AdminAssignmentService assignmentService;

    public AdminAssignmentController(
            AdminAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    // Assign faculty to a student enrollment
    @PutMapping("/{enrollmentId}/faculty/{facultyId}")
    public StudentEnrollment assignFaculty(
            @PathVariable Long enrollmentId,
            @PathVariable Long facultyId) {

        return assignmentService.assignFaculty(
                enrollmentId, facultyId
        );
    }

    // Get assignments for a faculty member
    @GetMapping("/faculty/{facultyId}")
    public List<StudentEnrollment> getFacultyAssignments(
            @PathVariable Long facultyId) {

        return assignmentService.getFacultyAssignments(facultyId);
    }

    // Remove faculty assignment
    @DeleteMapping("/{enrollmentId}/faculty")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFacultyAssignment(
            @PathVariable Long enrollmentId) {

        assignmentService.removeFacultyAssignment(enrollmentId);
    }
}