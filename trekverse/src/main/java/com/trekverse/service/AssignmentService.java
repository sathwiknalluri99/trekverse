package com.trekverse.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Assignment;
import com.trekverse.repository.AssignmentRepository;
import com.trekverse.repository.SubjectRepository;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final SubjectRepository subjectRepository;

    public AssignmentService(
            AssignmentRepository assignmentRepository,
            SubjectRepository subjectRepository) {
        this.assignmentRepository = assignmentRepository;
        this.subjectRepository = subjectRepository;
    }

    @Transactional
    public Assignment saveAssignment(Assignment assignment) {
        validateAssignment(assignment);
        validateSubject(assignment.getSubjectId());

        assignment.setAssignmentTitle(
                assignment.getAssignmentTitle().trim());

        return assignmentRepository.save(assignment);
    }

    @Transactional(readOnly = true)
    public List<Assignment> getAllAssignments() {
        return assignmentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Assignment getAssignmentById(Long id) {
        validateId(id);

        return assignmentRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Assignment not found"));
    }

    @Transactional(readOnly = true)
    public List<Assignment> getAssignmentsBySubject(Long subjectId) {
        validateSubject(subjectId);
        return assignmentRepository.findBySubjectId(subjectId);
    }

    @Transactional
    public Assignment updateAssignment(Long id, Assignment updated) {
        Assignment existing = getAssignmentById(id);

        validateAssignment(updated);
        validateSubject(updated.getSubjectId());

        existing.setSubjectId(updated.getSubjectId());
        existing.setAssignmentTitle(updated.getAssignmentTitle().trim());
        existing.setDescription(updated.getDescription());
        existing.setDueDate(updated.getDueDate());
        existing.setMaximumMarks(updated.getMaximumMarks());

        return assignmentRepository.save(existing);
    }

    @Transactional
    public void deleteAssignment(Long id) {
        assignmentRepository.delete(getAssignmentById(id));
    }

    private void validateAssignment(Assignment assignment) {
        if (assignment == null) {
            throw new IllegalArgumentException("Assignment details required");
        }

        if (assignment.getSubjectId() == null
                || assignment.getSubjectId() <= 0) {
            throw new IllegalArgumentException("Valid subject ID required");
        }

        if (assignment.getAssignmentTitle() == null
                || assignment.getAssignmentTitle().isBlank()
                || assignment.getAssignmentTitle().trim().length() > 150) {
            throw new IllegalArgumentException("Valid assignment title required");
        }

        if (assignment.getDescription() != null
                && assignment.getDescription().length() > 5000) {
            throw new IllegalArgumentException(
                    "Description cannot exceed 5000 characters");
        }

        BigDecimal marks = assignment.getMaximumMarks();

        if (marks == null || marks.signum() <= 0
                || marks.scale() > 2
                || marks.compareTo(new BigDecimal("9999.99")) > 0) {
            throw new IllegalArgumentException("Invalid maximum marks");
        }
    }

    private void validateSubject(Long subjectId) {
        if (subjectId == null || subjectId <= 0
                || !subjectRepository.existsById(subjectId)) {
            throw new IllegalArgumentException("Subject not found");
        }
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid assignment ID");
        }
    }
}