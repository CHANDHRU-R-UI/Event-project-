package com.eventms.controller;

import com.eventms.dto.request.QrPassPdfRequest;
import com.eventms.dto.request.RegistrationRequest;
import com.eventms.dto.request.ReissueQrRequest;
import com.eventms.dto.response.PublicTicketResponse;
import com.eventms.dto.response.RegistrationSuccessResponse;
import com.eventms.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST endpoints for student registration, ticket lookup,
 * QR pass re-issuance/PDF download, and participation certificate download.
 */
@RestController
@RequestMapping("/api/public")
public class PublicRegistrationController {

    private final RegistrationService registrationService;

    public PublicRegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/events/{id}/registrations")
    public ResponseEntity<RegistrationSuccessResponse> register(
            @PathVariable Long id,
            @Valid @RequestBody RegistrationRequest request) {
        RegistrationSuccessResponse response = registrationService.registerForEvent(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/registrations/{registrationCode}/ticket")
    public ResponseEntity<PublicTicketResponse> getTicket(@PathVariable String registrationCode) {
        return ResponseEntity.ok(registrationService.getPublicTicket(registrationCode));
    }

    @PostMapping("/registrations/{registrationCode}/reissue-qr")
    public ResponseEntity<RegistrationSuccessResponse> reissueQr(
            @PathVariable String registrationCode,
            @Valid @RequestBody ReissueQrRequest request) {
        return ResponseEntity.ok(registrationService.reissueQrPass(registrationCode, request));
    }

    @PostMapping("/registrations/{registrationCode}/pass-pdf")
    public ResponseEntity<byte[]> downloadPassPdf(
            @PathVariable String registrationCode,
            @Valid @RequestBody QrPassPdfRequest request) {
        byte[] pdfBytes = registrationService.generatePassPdf(registrationCode, request.getQrToken());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"qr-pass-" + sanitizeFilename(registrationCode) + ".pdf\"")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdfBytes);
    }

    @GetMapping("/registrations/{registrationCode}/certificate")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable String registrationCode) {
        byte[] pdfBytes = registrationService.generateCertificatePdf(registrationCode);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"certificate-" + sanitizeFilename(registrationCode) + ".pdf\"")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdfBytes);
    }

    private String sanitizeFilename(String code) {
        return code.replaceAll("[^A-Za-z0-9_-]", "");
    }
}

