
package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Faculty;
import com.trekverse.service.FacultyService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/faculty")
@PreAuthorize("hasRole('ADMIN')")
public class FacultyController {

    private final FacultyService facultyService;

    public FacultyController(FacultyService facultyService) {
        this.facultyService = facultyService;
    }

    // CREATE: Add faculty
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Faculty addFaculty(@Valid @RequestBody Faculty faculty) {
        return facultyService.saveFaculty(faculty);
    }

    // READ: Get all faculty
    @GetMapping
    public List<Faculty> getAllFaculty() {
        return facultyService.getAllFaculty();
    }

    // READ: Get faculty by ID
    @GetMapping("/{id}")
    public Faculty getFacultyById(@PathVariable Long id) {
        return facultyService.getFacultyById(id);
    }

    // UPDATE: Update faculty
    @PutMapping("/{id}")
    public Faculty updateFaculty(
            @PathVariable Long id,
            @Valid @RequestBody Faculty faculty) {

        return facultyService.updateFaculty(id, faculty);
    }

    // DELETE: Delete faculty
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFaculty(@PathVariable Long id) {
        facultyService.deleteFaculty(id);
    }
}
