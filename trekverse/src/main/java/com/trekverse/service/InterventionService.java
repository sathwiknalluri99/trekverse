
package com.trekverse.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.trekverse.entity.Intervention;
import com.trekverse.repository.InterventionRepository;

@Service
@Transactional
public class InterventionService {

    private final InterventionRepository interventionRepository;
    private final FacultyDashboardService facultyDashboardService;

    private static final Set<String> VALID_STATUSES =
            Set.of("PENDING", "IN_PROGRESS", "COMPLETED");

    public InterventionService(
            InterventionRepository interventionRepository,
            FacultyDashboardService facultyDashboardService) {

        this.interventionRepository = interventionRepository;
        this.facultyDashboardService = facultyDashboardService;
    }

    // Create an intervention for an assigned student
    public Intervention createIntervention(
            String facultyEmail,
            Long studentId,
            String actionTaken,
            String facultyRemarks,
            LocalDate followUpDate) {

        Long facultyId = getAuthorizedFacultyId(
                facultyEmail, studentId);

        validateText(actionTaken, 1000, "Action taken", true);
        validateText(facultyRemarks, 2000, "Faculty remarks", false);

        Intervention intervention = new Intervention();

        intervention.setStudentId(studentId);
        intervention.setFacultyId(facultyId);
        intervention.setActionTaken(actionTaken.trim());
        intervention.setFacultyRemarks(
                normalizeOptionalText(facultyRemarks));
        intervention.setFollowUpDate(followUpDate);
        intervention.setFollowUpStatus("PENDING");

        return interventionRepository.save(intervention);
    }

    // Get interventions for an assigned student
    @Transactional(readOnly = true)
    public List<Intervention> getStudentInterventions(
            String facultyEmail, Long studentId) {

        Long facultyId = getAuthorizedFacultyId(
                facultyEmail, studentId);

        return interventionRepository
                .findByFacultyIdAndStudentIdOrderByCreatedAtDesc(
                        facultyId, studentId);
    }

    // Get all interventions created by the logged-in faculty
    @Transactional(readOnly = true)
    public List<Intervention> getFacultyInterventions(
            String facultyEmail) {

        Long facultyId = getFacultyId(facultyEmail);

        return interventionRepository
                .findByFacultyIdOrderByCreatedAtDesc(facultyId);
    }

    // Update an existing intervention
    public Intervention updateIntervention(
            String facultyEmail,
            Long interventionId,
            String followUpStatus,
            String facultyRemarks,
            LocalDate followUpDate,
            String outcome) {

        Long facultyId = getFacultyId(facultyEmail);

        if (interventionId == null || interventionId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid intervention ID is required");
        }

        Intervention intervention = interventionRepository
                .findById(interventionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Intervention not found"));

        if (!intervention.getFacultyId().equals(facultyId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to update this intervention");
        }

        if (followUpStatus != null && !followUpStatus.isBlank()) {

            String status = followUpStatus.trim().toUpperCase();

            if (!VALID_STATUSES.contains(status)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid status. Use PENDING, IN_PROGRESS or COMPLETED");
            }

            intervention.setFollowUpStatus(status);
        }

        if (facultyRemarks != null) {
            validateText(
                    facultyRemarks, 2000,
                    "Faculty remarks", false);

            intervention.setFacultyRemarks(
                    normalizeOptionalText(facultyRemarks));
        }

        if (followUpDate != null) {
            intervention.setFollowUpDate(followUpDate);
        }

        if (outcome != null) {
            validateText(outcome, 2000, "Outcome", false);

            intervention.setOutcome(
                    normalizeOptionalText(outcome));
        }

        return interventionRepository.save(intervention);
    }

    // Check whether the logged-in faculty is assigned to the student
    private Long getAuthorizedFacultyId(
            String facultyEmail, Long studentId) {

        if (studentId == null || studentId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid student ID is required");
        }

        Long facultyId = getFacultyId(facultyEmail);

        boolean assigned = facultyDashboardService
                .isStudentAssignedToFaculty(
                        facultyEmail, studentId);

        if (!assigned) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This student is not assigned to you");
        }

        return facultyId;
    }

    private Long getFacultyId(String facultyEmail) {

        if (facultyEmail == null || facultyEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Faculty authentication is required");
        }

        Long facultyId = facultyDashboardService
                .getFacultyIdByEmail(facultyEmail);

        if (facultyId == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Faculty record not found");
        }

        return facultyId;
    }

    private void validateText(
            String value,
            int maximumLength,
            String fieldName,
            boolean required) {

        if (required && (value == null || value.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " is required");
        }

        if (value != null && value.length() > maximumLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " cannot exceed "
                            + maximumLength + " characters");
        }
    }

    private String normalizeOptionalText(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
