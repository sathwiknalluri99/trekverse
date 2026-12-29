
package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.trekverse.service.AdminStudentService;

@RestController
@RequestMapping("/api/admin/students")
@PreAuthorize("hasRole('ADMIN')")
public class AdminStudentController {

    private final AdminStudentService adminStudentService;

    public AdminStudentController(AdminStudentService adminStudentService) {
        this.adminStudentService = adminStudentService;
    }

    public record StudentRequest(
            String fullName,
            String email,
            String password,
            Long departmentId,
            String rollNumber,
            Integer admissionYear,
            Integer currentSemester) {
    }

    public record StudentResponse(
            Long studentId,
            Long userId,
            String fullName,
            String email,
            Long departmentId,
            String rollNumber,
            Integer admissionYear,
            Integer currentSemester) {
    }

    @GetMapping
    public List<StudentResponse> getAllStudents() {
        return adminStudentService.getAllStudents();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse createStudent(
            @RequestBody StudentRequest request) {
        return adminStudentService.createStudent(request);
    }

    @PutMapping("/{studentId}")
    public StudentResponse updateStudent(
            @PathVariable Long studentId,
            @RequestBody StudentRequest request) {
        return adminStudentService.updateStudent(studentId, request);
    }

    @DeleteMapping("/{studentId}")
    public String deleteStudent(@PathVariable Long studentId) {
        adminStudentService.deleteStudent(studentId);
        return "Student deleted successfully";
    }
}
