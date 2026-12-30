package io.transportproject.Transport.controller;

import io.transportproject.Transport.dto.response.report.CredentialSummaryResponse;
import io.transportproject.Transport.dto.response.report.DocumentReviewSummaryResponse;
import io.transportproject.Transport.dto.response.report.InstituteShiftStudentCountResponse;
import io.transportproject.Transport.dto.response.report.InstituteStudentCountResponse;
import io.transportproject.Transport.dto.response.report.MunicipalReportOverviewResponse;
import io.transportproject.Transport.dto.response.report.ShiftStudentCountResponse;
import io.transportproject.Transport.service.MunicipalReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/reports")
@RequiredArgsConstructor
public class MunicipalReportController {

    private final MunicipalReportService service;

    @GetMapping("/overview")
    public ResponseEntity<MunicipalReportOverviewResponse> getOverview() {
        return ResponseEntity.ok(service.getOverview());
    }

    @GetMapping("/students/by-institute")
    public ResponseEntity<List<InstituteStudentCountResponse>> getStudentsByInstitute() {
        return ResponseEntity.ok(service.getStudentsByInstitute());
    }

    @GetMapping("/students/by-shift")
    public ResponseEntity<List<ShiftStudentCountResponse>> getStudentsByShift() {
        return ResponseEntity.ok(service.getStudentsByShift());
    }

    @GetMapping("/students/by-institute-and-shift")
    public ResponseEntity<List<InstituteShiftStudentCountResponse>> getStudentsByInstituteAndShift() {
        return ResponseEntity.ok(service.getStudentsByInstituteAndShift());
    }

    @GetMapping("/documents/summary")
    public ResponseEntity<DocumentReviewSummaryResponse> getDocumentReviewSummary() {
        return ResponseEntity.ok(service.getDocumentReviewSummary());
    }

    @GetMapping("/credentials/summary")
    public ResponseEntity<CredentialSummaryResponse> getCredentialSummary() {
        return ResponseEntity.ok(service.getCredentialSummary());
    }
}
