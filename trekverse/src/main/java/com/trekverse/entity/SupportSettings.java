package com.trekverse.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "support_settings")
public class SupportSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "settings_id")
    private Long settingsId;

    @Column(name = "attendance_threshold",
            nullable = false, precision = 5, scale = 2)
    private BigDecimal attendanceThreshold;

    @Column(name = "marks_threshold",
            nullable = false, precision = 5, scale = 2)
    private BigDecimal marksThreshold;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public SupportSettings() {
    }

    @PreUpdate
    @PrePersist
    public void updateTimestamp() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getSettingsId() {
        return settingsId;
    }

    public void setSettingsId(Long settingsId) {
        this.settingsId = settingsId;
    }

    public BigDecimal getAttendanceThreshold() {
        return attendanceThreshold;
    }

    public void setAttendanceThreshold(BigDecimal attendanceThreshold) {
        this.attendanceThreshold = attendanceThreshold;
    }

    public BigDecimal getMarksThreshold() {
        return marksThreshold;
    }

    public void setMarksThreshold(BigDecimal marksThreshold) {
        this.marksThreshold = marksThreshold;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}