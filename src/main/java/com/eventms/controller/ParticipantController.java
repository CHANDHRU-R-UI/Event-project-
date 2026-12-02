package com.eventms.controller;

import com.eventms.dto.response.ParticipantResponse;
import com.eventms.service.AttendanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Organizer-only REST endpoints for searching, filtering, and inspecting participants.
 */
@RestController
public class ParticipantController {

    private final AttendanceService attendanceService;

    public ParticipantController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/api/events/{id}/registrations")
    public ResponseEntity<List<ParticipantResponse>> listEventParticipants(
            @PathVariable Long id,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            Authentication authentication) {
        return ResponseEntity.ok(
            attendanceService.getEventParticipants(id, search, status, authentication.getName())
        );
    }

    @GetMapping("/api/registrations/{id}")
    public ResponseEntity<ParticipantResponse> getRegistrationDetails(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(
            attendanceService.getRegistrationDetails(id, authentication.getName())
        );
    }
}

