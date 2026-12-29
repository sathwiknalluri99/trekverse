
package com.trekverse.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Semester;
import com.trekverse.repository.SemesterRepository;

@Service
public class SemesterService {

    private final SemesterRepository semesterRepository;

    public SemesterService(SemesterRepository semesterRepository) {
        this.semesterRepository = semesterRepository;
    }

    // CREATE: Add semester
    @Transactional
    public Semester saveSemester(Semester semester) {

        validateSemester(semester);

        String academicYear = semester.getAcademicYear().trim();

        if (semesterRepository.existsBySemesterNumberAndAcademicYear(
                semester.getSemesterNumber(), academicYear)) {

            throw new IllegalArgumentException(
                    "This semester already exists for the academic year.");
        }

        semester.setAcademicYear(academicYear);

        return semesterRepository.save(semester);
    }

    // READ: Get all semesters
    @Transactional(readOnly = true)
    public List<Semester> getAllSemesters() {
        return semesterRepository.findAll();
    }

    // READ: Get semester by ID
    @Transactional(readOnly = true)
    public Semester getSemesterById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid semester ID.");
        }

        return semesterRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Semester not found with ID: " + id));
    }

    // READ: Find by semester number
    @Transactional(readOnly = true)
    public List<Semester> getBySemesterNumber(Integer semesterNumber) {

        if (semesterNumber == null
                || semesterNumber < 1
                || semesterNumber > 12) {

            throw new IllegalArgumentException(
                    "Semester number must be between 1 and 12.");
        }

        return semesterRepository.findBySemesterNumber(semesterNumber);
    }

    // READ: Find by academic year
    @Transactional(readOnly = true)
    public List<Semester> getByAcademicYear(String academicYear) {

        if (academicYear == null || academicYear.isBlank()) {
            throw new IllegalArgumentException(
                    "Academic year is required.");
        }

        return semesterRepository.findByAcademicYear(
                academicYear.trim());
    }

    // UPDATE: Update semester
    @Transactional
    public Semester updateSemester(Long id, Semester updatedSemester) {

        validateSemester(updatedSemester);

        Semester existingSemester = getSemesterById(id);

        String academicYear = updatedSemester.getAcademicYear().trim();

        if (semesterRepository
                .existsBySemesterNumberAndAcademicYearAndSemesterIdNot(
                        updatedSemester.getSemesterNumber(),
                        academicYear,
                        id)) {

            throw new IllegalArgumentException(
                    "This semester already exists for the academic year.");
        }

        existingSemester.setSemesterNumber(
                updatedSemester.getSemesterNumber());

        existingSemester.setAcademicYear(academicYear);

        existingSemester.setStartDate(updatedSemester.getStartDate());

        existingSemester.setEndDate(updatedSemester.getEndDate());

        return semesterRepository.save(existingSemester);
    }

    // DELETE: Delete semester
    @Transactional
    public void deleteSemester(Long id) {

        Semester semester = getSemesterById(id);

        semesterRepository.delete(semester);
    }

    // Validate semester details
    private void validateSemester(Semester semester) {

        if (semester == null) {
            throw new IllegalArgumentException(
                    "Semester details are required.");
        }

        if (semester.getSemesterNumber() == null
                || semester.getSemesterNumber() < 1
                || semester.getSemesterNumber() > 12) {

            throw new IllegalArgumentException(
                    "Semester number must be between 1 and 12.");
        }

        if (semester.getAcademicYear() == null
                || semester.getAcademicYear().isBlank()) {

            throw new IllegalArgumentException(
                    "Academic year is required.");
        }

        if (semester.getAcademicYear().trim().length() > 20) {
            throw new IllegalArgumentException(
                    "Academic year cannot exceed 20 characters.");
        }

        LocalDate startDate = semester.getStartDate();
        LocalDate endDate = semester.getEndDate();

        if (startDate != null && endDate != null
                && endDate.isBefore(startDate)) {

            throw new IllegalArgumentException(
                    "End date cannot be before start date.");
        }
    }
}
