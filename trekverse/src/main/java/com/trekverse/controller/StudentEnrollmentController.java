
package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.StudentEnrollment;
import com.trekverse.service.StudentEnrollmentService;

@RestController
@RequestMapping("/api/enrollments")
@PreAuthorize("hasRole('ADMIN')")
public class StudentEnrollmentController {

    private final StudentEnrollmentService enrollmentService;

    public StudentEnrollmentController(
            StudentEnrollmentService enrollmentService) {

        this.enrollmentService = enrollmentService;
    }

    // CREATE: Add enrollment
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentEnrollment addEnrollment(
            @RequestBody StudentEnrollment enrollment) {

        return enrollmentService.saveEnrollment(enrollment);
    }

    // READ: Get all enrollments
    @GetMapping
    public List<StudentEnrollment> getAllEnrollments() {

        return enrollmentService.getAllEnrollments();
    }

    // READ: Get enrollment by ID
    @GetMapping("/{id}")
    public StudentEnrollment getEnrollmentById(
            @PathVariable Long id) {

        return enrollmentService.getEnrollmentById(id);
    }

    // READ: Get enrollments by student
    @GetMapping("/student/{studentId}")
    public List<StudentEnrollment> getByStudent(
            @PathVariable Long studentId) {

        return enrollmentService.getEnrollmentsByStudent(studentId);
    }

    // READ: Get enrollments by subject
    @GetMapping("/subject/{subjectId}")
    public List<StudentEnrollment> getBySubject(
            @PathVariable Long subjectId) {

        return enrollmentService.getEnrollmentsBySubject(subjectId);
    }

    // READ: Get enrollments by semester
    @GetMapping("/semester/{semesterId}")
    public List<StudentEnrollment> getBySemester(
            @PathVariable Long semesterId) {

        return enrollmentService.getEnrollmentsBySemester(semesterId);
    }

    // READ: Get enrollments by faculty
    @GetMapping("/faculty/{facultyId}")
    public List<StudentEnrollment> getByFaculty(
            @PathVariable Long facultyId) {

        return enrollmentService.getEnrollmentsByFaculty(facultyId);
    }

    // UPDATE: Update enrollment
    @PutMapping("/{id}")
    public StudentEnrollment updateEnrollment(
            @PathVariable Long id,
            @RequestBody StudentEnrollment enrollment) {

        return enrollmentService.updateEnrollment(id, enrollment);
    }

    // DELETE: Delete enrollment
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEnrollment(@PathVariable Long id) {

        enrollmentService.deleteEnrollment(id);
    }
}
