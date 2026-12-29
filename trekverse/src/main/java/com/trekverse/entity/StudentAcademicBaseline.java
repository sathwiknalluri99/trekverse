
package com.trekverse.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(
    name = "student_academic_baselines",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_baseline_student",
            columnNames = "student_id"
        )
    }
)
public class StudentAcademicBaseline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "baseline_id")
    private Long baselineId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "previous_cgpa", precision = 4, scale = 2)
    private BigDecimal previousCgpa;

    @Column(name = "previous_backlogs", nullable = false)
    private Integer previousBacklogs = 0;

    @Column(name = "academic_period", length = 50)
    private String academicPeriod;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public StudentAcademicBaseline() {
    }

    public Long getBaselineId() {
        return baselineId;
    }

    public void setBaselineId(Long baselineId) {
        this.baselineId = baselineId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public BigDecimal getPreviousCgpa() {
        return previousCgpa;
    }

    public void setPreviousCgpa(BigDecimal previousCgpa) {
        this.previousCgpa = previousCgpa;
    }

    public Integer getPreviousBacklogs() {
        return previousBacklogs;
    }

    public void setPreviousBacklogs(Integer previousBacklogs) {
        this.previousBacklogs = previousBacklogs;
    }

    public String getAcademicPeriod() {
        return academicPeriod;
    }

    public void setAcademicPeriod(String academicPeriod) {
        this.academicPeriod = academicPeriod;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
