
package com.trekverse.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.SubjectGrade;
import com.trekverse.service.SubjectGradeService;

@RestController
@RequestMapping("/api/grades")
public class SubjectGradeController {

    private final SubjectGradeService service;

    public SubjectGradeController(SubjectGradeService service) {
        this.service = service;
    }

    // ADMIN: ADD SUBJECT GRADE
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SubjectGrade> create(
            @RequestBody SubjectGrade grade) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.save(grade));
    }

    // ADMIN: UPDATE SUBJECT GRADE
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SubjectGrade> update(
            @PathVariable Long id,
            @RequestBody SubjectGrade grade) {

        return ResponseEntity.ok(
                service.update(id, grade)
        );
    }

    // ADMIN: DELETE SUBJECT GRADE
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id) {

        service.delete(id);

        return ResponseEntity.noContent().build();
    }

    // ADMIN: VIEW ALL STUDENT GRADES
    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAllGrades() {

        return ResponseEntity.ok(
                service.getAllGradeRows()
        );
    }

    // STUDENT: VIEW OWN GRADES
    // ADMIN: VIEW ANY STUDENT GRADES
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<Map<String, Object>>> getStudentGrades(
            @PathVariable Long studentId,
            Authentication authentication) {

        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!isAdmin(authentication)
                && !service.canAccessStudent(
                        authentication.getName(), studentId)) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                service.getStudentGrades(studentId)
        );
    }

    // STUDENT: VIEW OWN CGPA SUMMARY
    // ADMIN: VIEW ANY STUDENT CGPA SUMMARY
    @GetMapping("/student/{studentId}/summary")
    public ResponseEntity<Map<String, Object>> getSummary(
            @PathVariable Long studentId,
            Authentication authentication) {

        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!isAdmin(authentication)
                && !service.canAccessStudent(
                        authentication.getName(), studentId)) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                service.getSummary(studentId)
        );
    }

    // CHECK ADMIN ROLE
    private boolean isAdmin(Authentication authentication) {

        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority())
                );
    }
}
