
package com.trekverse.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Subject;
import com.trekverse.repository.DepartmentRepository;
import com.trekverse.repository.SubjectRepository;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final DepartmentRepository departmentRepository;

    public SubjectService(
            SubjectRepository subjectRepository,
            DepartmentRepository departmentRepository) {

        this.subjectRepository = subjectRepository;
        this.departmentRepository = departmentRepository;
    }

    // CREATE: Add a subject
    @Transactional
    public Subject saveSubject(Subject subject) {

        validateSubject(subject);

        String subjectCode = subject.getSubjectCode()
                .trim().toUpperCase();

        if (subjectRepository.existsBySubjectCode(subjectCode)) {
            throw new IllegalArgumentException(
                    "Subject code already exists.");
        }

        validateDepartment(subject.getDepartmentId());
        validateCredits(subject.getCredits());

        subject.setSubjectCode(subjectCode);
        subject.setSubjectName(subject.getSubjectName().trim());

        return subjectRepository.save(subject);
    }

    // READ: Get all subjects
    @Transactional(readOnly = true)
    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    // READ: Get subject by ID
    @Transactional(readOnly = true)
    public Subject getSubjectById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid subject ID.");
        }

        return subjectRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Subject not found with ID: " + id));
    }

    // UPDATE: Update subject
    @Transactional
    public Subject updateSubject(Long id, Subject updatedSubject) {

        validateSubject(updatedSubject);

        Subject existingSubject = getSubjectById(id);

        String newSubjectCode = updatedSubject.getSubjectCode()
                .trim().toUpperCase();

        if (subjectRepository.existsBySubjectCodeAndSubjectIdNot(
                newSubjectCode, id)) {

            throw new IllegalArgumentException(
                    "Subject code already exists.");
        }

        validateDepartment(updatedSubject.getDepartmentId());
        validateCredits(updatedSubject.getCredits());

        existingSubject.setSubjectCode(newSubjectCode);
        existingSubject.setSubjectName(
                updatedSubject.getSubjectName().trim());
        existingSubject.setCredits(updatedSubject.getCredits());
        existingSubject.setDepartmentId(
                updatedSubject.getDepartmentId());

        return subjectRepository.save(existingSubject);
    }

    // DELETE: Delete subject
    @Transactional
    public void deleteSubject(Long id) {

        Subject subject = getSubjectById(id);

        subjectRepository.delete(subject);
    }

    // Validate subject information
    private void validateSubject(Subject subject) {

        if (subject == null) {
            throw new IllegalArgumentException(
                    "Subject details are required.");
        }

        if (subject.getSubjectCode() == null
                || subject.getSubjectCode().isBlank()) {

            throw new IllegalArgumentException(
                    "Subject code is required.");
        }

        if (subject.getSubjectCode().trim().length() > 30) {
            throw new IllegalArgumentException(
                    "Subject code cannot exceed 30 characters.");
        }

        if (subject.getSubjectName() == null
                || subject.getSubjectName().isBlank()) {

            throw new IllegalArgumentException(
                    "Subject name is required.");
        }

        if (subject.getSubjectName().trim().length() > 150) {
            throw new IllegalArgumentException(
                    "Subject name cannot exceed 150 characters.");
        }

        if (subject.getDepartmentId() == null
                || subject.getDepartmentId() <= 0) {

            throw new IllegalArgumentException(
                    "Valid department ID is required.");
        }

        validateCredits(subject.getCredits());
    }

    // Validate subject credits
    private void validateCredits(BigDecimal credits) {

        if (credits == null
                || credits.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Subject credits must be greater than zero.");
        }

        // Database column is DECIMAL(3,1).
        if (credits.compareTo(new BigDecimal("99.9")) > 0
                || credits.scale() > 1) {

            throw new IllegalArgumentException(
                    "Credits must fit DECIMAL(3,1), for example 3.0.");
        }
    }

    // Validate department exists
    private void validateDepartment(Long departmentId) {

        departmentRepository.findById(departmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Department not found with ID: "
                                        + departmentId));
    }
}
