
package com.trekverse.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(
    name = "subject_grades",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_subject_grade_enrollment",
            columnNames = "enrollment_id"
        )
    }
)
public class SubjectGrade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "subject_grade_id")
    private Long subjectGradeId;

    @Column(name = "enrollment_id", nullable = false)
    private Long enrollmentId;

    @Column(name = "grade_letter", nullable = false, length = 5)
    private String gradeLetter;

    @Column(
        name = "grade_point",
        nullable = false,
        precision = 4,
        scale = 2
    )
    private BigDecimal gradePoint;

    @Column(name = "backlog", nullable = false)
    private boolean backlog;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public SubjectGrade() {
    }

    public Long getSubjectGradeId() {
        return subjectGradeId;
    }

    public void setSubjectGradeId(Long subjectGradeId) {
        this.subjectGradeId = subjectGradeId;
    }

    public Long getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(Long enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public String getGradeLetter() {
        return gradeLetter;
    }

    public void setGradeLetter(String gradeLetter) {
        this.gradeLetter = gradeLetter;
    }

    public BigDecimal getGradePoint() {
        return gradePoint;
    }

    public void setGradePoint(BigDecimal gradePoint) {
        this.gradePoint = gradePoint;
    }

    public boolean isBacklog() {
        return backlog;
    }

    public void setBacklog(boolean backlog) {
        this.backlog = backlog;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
