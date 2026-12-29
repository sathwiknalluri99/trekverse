
package com.trekverse.controller;

import java.math.BigDecimal;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Student;
import com.trekverse.entity.StudentAcademicBaseline;
import com.trekverse.entity.User;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.UserRepository;
import com.trekverse.service.StudentAcademicBaselineService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/academic-baselines")
public class StudentAcademicBaselineController {

    private final StudentAcademicBaselineService baselineService;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public StudentAcademicBaselineController(
            StudentAcademicBaselineService baselineService,
            StudentRepository studentRepository,
            UserRepository userRepository) {

        this.baselineService = baselineService;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    // Admin: Add or update previous academic information
    @PostMapping("/admin/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public BaselineResponse saveOrUpdate(
            @PathVariable Long studentId,
            @Valid @RequestBody BaselineRequest request) {

        StudentAcademicBaseline baseline =
                baselineService.saveOrUpdate(
                        studentId,
                        request.previousCgpa(),
                        request.previousBacklogs(),
                        request.academicPeriod()
                );

        return toResponse(baseline);
    }

    // Admin: View a student's previous academic information
    @GetMapping("/admin/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public BaselineResponse getStudentBaseline(
            @PathVariable Long studentId) {

        return toResponse(
                baselineService.getByStudentId(studentId)
        );
    }

    // Student: View only their own previous academic information
    @GetMapping("/my-baseline")
    @PreAuthorize("hasRole('STUDENT')")
    public BaselineResponse getMyBaseline(
            Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found."));

        Student student = studentRepository.findByUserId(user.getUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Student profile not found."));

        return toResponse(
                baselineService.getByStudentId(student.getStudentId())
        );
    }

    private BaselineResponse toResponse(StudentAcademicBaseline baseline) {
        return new BaselineResponse(
                baseline.getStudentId(),
                baseline.getPreviousCgpa(),
                baseline.getPreviousBacklogs(),
                baseline.getAcademicPeriod()
        );
    }

    public record BaselineRequest(

            @DecimalMin("0.00")
            @DecimalMax("10.00")
            BigDecimal previousCgpa,

            @NotNull
            @PositiveOrZero
            Integer previousBacklogs,

            @Size(max = 50)
            String academicPeriod
    ) {}

    public record BaselineResponse(
            Long studentId,
            BigDecimal previousCgpa,
            Integer previousBacklogs,
            String academicPeriod
    ) {}
}
