
package com.trekverse.controller;

import com.trekverse.service.AdminPdfReportService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPdfReportController {

    private final AdminPdfReportService adminPdfReportService;

    public AdminPdfReportController(
            AdminPdfReportService adminPdfReportService) {
        this.adminPdfReportService = adminPdfReportService;
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> downloadAdminReport() {

        byte[] pdf =
                adminPdfReportService.generateAdminReport();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=TREKVERSE_Admin_Analytics_Report.pdf"
                )
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
