package com.eventms.controller;

import com.eventms.dto.request.ManualCheckInRequest;
import com.eventms.dto.request.QrScanRequest;
import com.eventms.dto.response.AttendanceSummaryResponse;
import com.eventms.dto.response.CheckInResponse;
import com.eventms.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Organizer-only REST endpoints for QR check-in, manual check-in,
 * attendance records, summary statistics, and CSV report export.
 */
@RestController
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/api/attendance/scan")
    public ResponseEntity<CheckInResponse> scanQr(
            @Valid @RequestBody QrScanRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(attendanceService.scanQrCheckIn(request, authentication.getName()));
    }

    @PostMapping("/api/attendance/manual")
    public ResponseEntity<CheckInResponse> manualCheckIn(
            @Valid @RequestBody ManualCheckInRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(attendanceService.manualCheckIn(request, authentication.getName()));
    }

    @GetMapping("/api/events/{id}/attendance")
    public ResponseEntity<List<CheckInResponse>> listEventAttendance(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(attendanceService.getEventAttendance(id, authentication.getName()));
    }

    @GetMapping("/api/events/{id}/attendance/summary")
    public ResponseEntity<AttendanceSummaryResponse> getSummary(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(attendanceService.getEventAttendanceSummary(id, authentication.getName()));
    }

    @GetMapping("/api/events/{id}/attendance/export")
    public ResponseEntity<byte[]> exportCsv(
            @PathVariable Long id,
            Authentication authentication) {
        String csv = attendanceService.exportEventAttendanceCsv(id, authentication.getName());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"attendance-event-" + id + ".csv\"")
            .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
            .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}

