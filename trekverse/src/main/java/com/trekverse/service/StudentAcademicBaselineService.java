
package com.trekverse.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Student;
import com.trekverse.entity.StudentAcademicBaseline;
import com.trekverse.repository.StudentAcademicBaselineRepository;
import com.trekverse.repository.StudentRepository;

@Service
public class StudentAcademicBaselineService {

    private final StudentAcademicBaselineRepository baselineRepository;
    private final StudentRepository studentRepository;

    public StudentAcademicBaselineService(
            StudentAcademicBaselineRepository baselineRepository,
            StudentRepository studentRepository) {

        this.baselineRepository = baselineRepository;
        this.studentRepository = studentRepository;
    }

    // SAVE OR UPDATE PREVIOUS ACADEMIC RECORDS
    @Transactional
    public StudentAcademicBaseline saveOrUpdate(
            Long studentId,
            BigDecimal previousCgpa,
            Integer previousBacklogs,
            String academicPeriod) {

        validate(previousCgpa, previousBacklogs);

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found."));

        StudentAcademicBaseline baseline =
                baselineRepository.findByStudentId(studentId)
                        .orElseGet(StudentAcademicBaseline::new);

        baseline.setStudentId(student.getStudentId());
        baseline.setPreviousCgpa(previousCgpa);
        baseline.setPreviousBacklogs(previousBacklogs);

        baseline.setAcademicPeriod(
                academicPeriod == null || academicPeriod.isBlank()
                        ? null
                        : academicPeriod.trim()
        );

        return baselineRepository.save(baseline);
    }

    // GET PREVIOUS ACADEMIC RECORDS
    @Transactional(readOnly = true)
    public StudentAcademicBaseline getByStudentId(Long studentId) {

        return baselineRepository.findByStudentId(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Previous academic record not found."
                        ));
    }

    // CHECK WHETHER PREVIOUS RECORDS EXIST
    @Transactional(readOnly = true)
    public boolean hasBaseline(Long studentId) {
        return baselineRepository.existsByStudentId(studentId);
    }

    // VALIDATE INPUT
    private void validate(
            BigDecimal previousCgpa,
            Integer previousBacklogs) {

        if (previousCgpa != null) {

            if (previousCgpa.compareTo(BigDecimal.ZERO) < 0
                    || previousCgpa.compareTo(BigDecimal.TEN) > 0) {

                throw new IllegalArgumentException(
                        "Previous CGPA must be between 0 and 10."
                );
            }
        }

        if (previousBacklogs == null || previousBacklogs < 0) {
            throw new IllegalArgumentException(
                    "Previous backlog count cannot be negative or null."
            );
        }
    }
}
