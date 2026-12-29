
package com.trekverse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.StudyPlanner;
import com.trekverse.repository.StudyPlannerRepository;
import com.trekverse.repository.StudentRepository;

@Service
public class StudyPlannerService {

    private final StudyPlannerRepository repository;
    private final StudentRepository studentRepository;

    public StudyPlannerService(
            StudyPlannerRepository repository,
            StudentRepository studentRepository) {

        this.repository = repository;
        this.studentRepository = studentRepository;
    }

    @Transactional
    public StudyPlanner createPlan(StudyPlanner plan) {

        validatePlan(plan);
        validateStudent(plan.getStudentId());

        plan.setGoalTitle(plan.getGoalTitle().trim());
        plan.setStatus("PENDING");

        return repository.save(plan);
    }

    @Transactional(readOnly = true)
    public List<StudyPlanner> getAllPlans() {

        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public StudyPlanner getPlanById(Long id) {

        validateId(id);

        return repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Study plan not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<StudyPlanner> getPlansByStudent(Long studentId) {

        validateStudent(studentId);

        return repository.findByStudentIdOrderByPlannedDateAsc(
                studentId);
    }

    @Transactional(readOnly = true)
    public List<StudyPlanner> getPlansByStatus(
            Long studentId, String status) {

        validateStudent(studentId);
        validateStatus(status);

        return repository.findByStudentIdAndStatus(
                studentId, status.trim().toUpperCase());
    }

    @Transactional
    public StudyPlanner updatePlan(Long id, StudyPlanner updatedPlan) {

        StudyPlanner existing = getPlanById(id);

        validatePlan(updatedPlan);

        if (!existing.getStudentId().equals(
                updatedPlan.getStudentId())) {
            throw new IllegalArgumentException(
                    "A study plan cannot be transferred to another student.");
        }

        existing.setGoalTitle(updatedPlan.getGoalTitle().trim());
        existing.setDescription(updatedPlan.getDescription());
        existing.setPlannedDate(updatedPlan.getPlannedDate());
        existing.setPlannedHours(updatedPlan.getPlannedHours());

        return repository.save(existing);
    }

    @Transactional
    public StudyPlanner updateStatus(Long id, String status) {

        StudyPlanner plan = getPlanById(id);

        validateStatus(status);

        plan.setStatus(status.trim().toUpperCase());

        return repository.save(plan);
    }

    @Transactional(readOnly = true)
    public StudyPlanner getStudentPlan(Long id, Long studentId) {

        validateStudent(studentId);
        validateId(id);

        return repository.findByPlanIdAndStudentId(id, studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Study plan not found for this student."));
    }

    @Transactional
    public StudyPlanner updateStudentPlan(
            Long id, Long studentId, StudyPlanner updatedPlan) {

        StudyPlanner existing = getStudentPlan(id, studentId);

        validatePlan(updatedPlan);

        existing.setGoalTitle(updatedPlan.getGoalTitle().trim());
        existing.setDescription(updatedPlan.getDescription());
        existing.setPlannedDate(updatedPlan.getPlannedDate());
        existing.setPlannedHours(updatedPlan.getPlannedHours());

        return repository.save(existing);
    }

    @Transactional
    public StudyPlanner updateStudentStatus(
            Long id, Long studentId, String status) {

        StudyPlanner plan = getStudentPlan(id, studentId);

        validateStatus(status);

        plan.setStatus(status.trim().toUpperCase());

        return repository.save(plan);
    }

    @Transactional
    public void deleteStudentPlan(Long id, Long studentId) {

        StudyPlanner plan = getStudentPlan(id, studentId);

        repository.delete(plan);
    }

    @Transactional
    public void deletePlan(Long id) {

        StudyPlanner plan = getPlanById(id);

        repository.delete(plan);
    }

    private void validatePlan(StudyPlanner plan) {

        if (plan == null) {
            throw new IllegalArgumentException(
                    "Study plan details are required.");
        }

        if (plan.getStudentId() == null
                || plan.getStudentId() <= 0) {
            throw new IllegalArgumentException(
                    "Valid student ID is required.");
        }

        if (plan.getGoalTitle() == null
                || plan.getGoalTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Goal title is required.");
        }

        if (plan.getGoalTitle().trim().length() > 150) {
            throw new IllegalArgumentException(
                    "Goal title cannot exceed 150 characters.");
        }

        if (plan.getDescription() != null
                && plan.getDescription().length() > 500) {
            throw new IllegalArgumentException(
                    "Description cannot exceed 500 characters.");
        }

        if (plan.getPlannedDate() == null) {
            throw new IllegalArgumentException(
                    "Planned date is required.");
        }

        if (plan.getPlannedHours() != null
                && (!Double.isFinite(plan.getPlannedHours())
                || plan.getPlannedHours() <= 0
                || plan.getPlannedHours() > 24)) {
            throw new IllegalArgumentException(
                    "Planned hours must be greater than 0 and at most 24.");
        }
    }

    private void validateStudent(Long studentId) {

        if (studentId == null || studentId <= 0) {
            throw new IllegalArgumentException(
                    "Valid student ID is required.");
        }

        if (!studentRepository.existsById(studentId)) {
            throw new IllegalArgumentException(
                    "Student not found with ID: " + studentId);
        }
    }

    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Valid study plan ID is required.");
        }
    }

    private void validateStatus(String status) {

        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException(
                    "Study plan status is required.");
        }

        if (!List.of("PENDING", "IN_PROGRESS", "COMPLETED")
                .contains(status.trim().toUpperCase())) {
            throw new IllegalArgumentException(
                    "Invalid status. Allowed values: PENDING, IN_PROGRESS, COMPLETED.");
        }
    }
}
