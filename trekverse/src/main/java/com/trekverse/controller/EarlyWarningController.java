
package com.trekverse.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.trekverse.service.EarlyWarningService;

@RestController
@RequestMapping("/api/early-warning")
public class EarlyWarningController {

    private final EarlyWarningService earlyWarningService;

    public EarlyWarningController(
            EarlyWarningService earlyWarningService) {
        this.earlyWarningService = earlyWarningService;
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<Map<String, Object>> evaluateStudent(
            @PathVariable Long studentId) {

        return ResponseEntity.ok(
                earlyWarningService.evaluateStudent(studentId));
    }
}
