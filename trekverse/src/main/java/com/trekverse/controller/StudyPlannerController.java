
package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.StudyPlanner;
import com.trekverse.entity.Student;
import com.trekverse.entity.User;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;
import com.trekverse.service.StudyPlannerService;

@RestController
@RequestMapping("/api/study-plans")
public class StudyPlannerController {

    private final StudyPlannerService service;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;

    public StudyPlannerController(
            StudyPlannerService service,
            UserRepository userRepository,
            StudentRepository studentRepository) {

        this.service = service;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
    }

    // STUDENT ENDPOINTS

    @PostMapping("/my-plans")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public StudyPlanner createMyPlan(
            @RequestBody StudyPlanner plan,
            Authentication authentication) {

        Long studentId = getCurrentStudentId(authentication);

        plan.setStudentId(studentId);

        return service.createPlan(plan);
    }

    @GetMapping("/my-plans")
    @PreAuthorize("hasRole('STUDENT')")
    public List<StudyPlanner> getMyPlans(
            Authentication authentication) {

        return service.getPlansByStudent(
                getCurrentStudentId(authentication));
    }

    @GetMapping("/my-plans/status/{status}")
    @PreAuthorize("hasRole('STUDENT')")
    public List<StudyPlanner> getMyPlansByStatus(
            @PathVariable String status,
            Authentication authentication) {

        return service.getPlansByStatus(
                getCurrentStudentId(authentication), status);
    }

    @PutMapping("/my-plans/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public StudyPlanner updateMyPlan(
            @PathVariable Long id,
            @RequestBody StudyPlanner plan,
            Authentication authentication) {

        Long studentId = getCurrentStudentId(authentication);

        return service.updateStudentPlan(id, studentId, plan);
    }

    @PatchMapping("/my-plans/{id}/status")
    @PreAuthorize("hasRole('STUDENT')")
    public StudyPlanner updateMyStatus(
            @PathVariable Long id,
            @RequestParam String status,
            Authentication authentication) {

        Long studentId = getCurrentStudentId(authentication);

        return service.updateStudentStatus(id, studentId, status);
    }

    @DeleteMapping("/my-plans/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('STUDENT')")
    public void deleteMyPlan(
            @PathVariable Long id,
            Authentication authentication) {

        service.deleteStudentPlan(
                id, getCurrentStudentId(authentication));
    }

    // ADMIN ENDPOINTS

    @PostMapping("/admin")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public StudyPlanner createPlanByAdmin(
            @RequestBody StudyPlanner plan) {

        return service.createPlan(plan);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public List<StudyPlanner> getAllPlans() {

        return service.getAllPlans();
    }

    @GetMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public StudyPlanner getPlanById(@PathVariable Long id) {

        return service.getPlanById(id);
    }

    @GetMapping("/admin/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<StudyPlanner> getPlansByStudent(
            @PathVariable Long studentId) {

        return service.getPlansByStudent(studentId);
    }

    @PutMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public StudyPlanner updatePlan(
            @PathVariable Long id,
            @RequestBody StudyPlanner plan) {

        return service.updatePlan(id, plan);
    }

    @PatchMapping("/admin/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public StudyPlanner updateStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        return service.updateStatus(id, status);
    }

    @DeleteMapping("/admin/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deletePlan(@PathVariable Long id) {

        service.deletePlan(id);
    }

    private Long getCurrentStudentId(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Authenticated user not found."));

        Student student = studentRepository.findByUserId(user.getUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Student profile not found."));

        return student.getStudentId();
    }
}
