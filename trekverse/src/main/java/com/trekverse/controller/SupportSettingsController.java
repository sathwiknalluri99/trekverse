package com.trekverse.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.SupportSettings;
import com.trekverse.service.SupportSettingsService;

@RestController
@RequestMapping("/api/admin/support-settings")
@PreAuthorize("hasRole('ADMIN')")
public class SupportSettingsController {

    private final SupportSettingsService service;

    public SupportSettingsController(SupportSettingsService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<SupportSettings> getSettings() {
        return ResponseEntity.ok(service.getSettings());
    }

    @PutMapping
    public ResponseEntity<?> updateSettings(
            @RequestBody Map<String, BigDecimal> request) {

        try {
            BigDecimal attendanceThreshold =
                    request.get("attendanceThreshold");

            BigDecimal marksThreshold =
                    request.get("marksThreshold");

            SupportSettings updated = service.updateSettings(
                    attendanceThreshold, marksThreshold);

            return ResponseEntity.ok(updated);

        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", exception.getMessage()));
        }
    }
}