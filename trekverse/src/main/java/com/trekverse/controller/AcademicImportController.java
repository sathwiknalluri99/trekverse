
package com.trekverse.controller;

import com.trekverse.dto.ImportResult;
import com.trekverse.service.AcademicImportService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/import")
@PreAuthorize("hasRole('ADMIN')")
public class AcademicImportController {

    private final AcademicImportService service;

    public AcademicImportController(AcademicImportService service) {
        this.service = service;
    }

    @PostMapping("/preview")
    public ResponseEntity<ImportResult> preview(
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type) throws Exception {

        return ResponseEntity.ok(service.preview(file, type));
    }

    @PostMapping("/commit")
    public ResponseEntity<ImportResult> commit(
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type) throws Exception {

        return ResponseEntity.ok(service.commit(file, type));
    }
}
