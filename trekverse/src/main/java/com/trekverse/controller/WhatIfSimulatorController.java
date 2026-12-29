
package com.trekverse.controller;

import com.trekverse.service.WhatIfSimulatorService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/simulator")
public class WhatIfSimulatorController {

    private final WhatIfSimulatorService whatIfSimulatorService;

    public WhatIfSimulatorController(
            WhatIfSimulatorService whatIfSimulatorService) {
        this.whatIfSimulatorService = whatIfSimulatorService;
    }

    @PostMapping("/student/{studentId}")
    public Map<String, Object> simulatePerformance(
            @PathVariable Long studentId,
            @RequestBody Map<String, Object> inputs) {

        return whatIfSimulatorService.simulate(studentId, inputs);
    }
}
