
package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Semester;
import com.trekverse.service.SemesterService;

@RestController
@RequestMapping("/api/semesters")
@PreAuthorize("hasRole('ADMIN')")
public class SemesterController {

    private final SemesterService semesterService;

    public SemesterController(SemesterService semesterService) {
        this.semesterService = semesterService;
    }

    // CREATE: Add semester
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Semester addSemester(@RequestBody Semester semester) {
        return semesterService.saveSemester(semester);
    }

    // READ: Get all semesters
    @GetMapping
    public List<Semester> getAllSemesters() {
        return semesterService.getAllSemesters();
    }

    // READ: Get semester by ID
    @GetMapping("/{id}")
    public Semester getSemesterById(@PathVariable Long id) {
        return semesterService.getSemesterById(id);
    }

    // READ: Get by semester number
    @GetMapping("/number/{semesterNumber}")
    public List<Semester> getBySemesterNumber(
            @PathVariable Integer semesterNumber) {

        return semesterService.getBySemesterNumber(semesterNumber);
    }

    // READ: Get by academic year
    @GetMapping("/academic-year/{academicYear}")
    public List<Semester> getByAcademicYear(
            @PathVariable String academicYear) {

        return semesterService.getByAcademicYear(academicYear);
    }

    // UPDATE: Update semester
    @PutMapping("/{id}")
    public Semester updateSemester(
            @PathVariable Long id,
            @RequestBody Semester semester) {

        return semesterService.updateSemester(id, semester);
    }

    // DELETE: Delete semester
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSemester(@PathVariable Long id) {
        semesterService.deleteSemester(id);
    }
}
