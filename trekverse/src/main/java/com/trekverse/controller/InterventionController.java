
package com.trekverse.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Intervention;
import com.trekverse.service.InterventionService;

@RestController
@RequestMapping("/api/interventions")
@PreAuthorize("hasRole('FACULTY')")
public class InterventionController {

    private final InterventionService interventionService;

    public InterventionController(
            InterventionService interventionService) {

        this.interventionService = interventionService;
    }

    public record CreateInterventionRequest(
            String actionTaken,
            String facultyRemarks,
            LocalDate followUpDate) {
    }

    public record UpdateInterventionRequest(
            String followUpStatus,
            String facultyRemarks,
            LocalDate followUpDate,
            String outcome) {
    }

    // Create intervention for an assigned student
    @PostMapping("/student/{studentId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Intervention createIntervention(
            @PathVariable Long studentId,
            @RequestBody CreateInterventionRequest request,
            Authentication authentication) {

        return interventionService.createIntervention(
                authentication.getName(),
                studentId,
                request.actionTaken(),
                request.facultyRemarks(),
                request.followUpDate());
    }

    // Get interventions for an assigned student
    @GetMapping("/student/{studentId}")
    public List<Intervention> getStudentInterventions(
            @PathVariable Long studentId,
            Authentication authentication) {

        return interventionService.getStudentInterventions(
                authentication.getName(),
                studentId);
    }

    // Get all interventions created by logged-in faculty
    @GetMapping("/my-interventions")
    public List<Intervention> getMyInterventions(
            Authentication authentication) {

        return interventionService.getFacultyInterventions(
                authentication.getName());
    }

    // Update intervention
    @PatchMapping("/{interventionId}")
    public Intervention updateIntervention(
            @PathVariable Long interventionId,
            @RequestBody UpdateInterventionRequest request,
            Authentication authentication) {

        return interventionService.updateIntervention(
                authentication.getName(),
                interventionId,
                request.followUpStatus(),
                request.facultyRemarks(),
                request.followUpDate(),
                request.outcome());
    }
}
