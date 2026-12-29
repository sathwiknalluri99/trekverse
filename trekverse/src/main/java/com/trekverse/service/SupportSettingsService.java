package com.trekverse.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.SupportSettings;
import com.trekverse.repository.SupportSettingsRepository;

@Service
@Transactional
public class SupportSettingsService {

    private final SupportSettingsRepository repository;

    public SupportSettingsService(SupportSettingsRepository repository) {
        this.repository = repository;
    }

    // Get current settings or create default settings
    public SupportSettings getSettings() {

        List<SupportSettings> settings = repository.findAll();

        if (!settings.isEmpty()) {
            return settings.get(0);
        }

        SupportSettings defaults = new SupportSettings();

        defaults.setAttendanceThreshold(
                new BigDecimal("75.00"));

        defaults.setMarksThreshold(
                new BigDecimal("40.00"));

        return repository.save(defaults);
    }

    // Update support thresholds
    public SupportSettings updateSettings(
            BigDecimal attendanceThreshold,
            BigDecimal marksThreshold) {

        validateThreshold(attendanceThreshold, "Attendance");
        validateThreshold(marksThreshold, "Marks");

        SupportSettings settings = getSettings();

        settings.setAttendanceThreshold(attendanceThreshold);
        settings.setMarksThreshold(marksThreshold);

        return repository.save(settings);
    }

    private void validateThreshold(
            BigDecimal value, String fieldName) {

        if (value == null
                || value.compareTo(BigDecimal.ZERO) < 0
                || value.compareTo(new BigDecimal("100")) > 0) {

            throw new IllegalArgumentException(
                    fieldName + " threshold must be between 0 and 100.");
        }
    }
}