package com.eventms.controller;

import com.eventms.dto.request.AdminOrganizerStatusRequest;
import com.eventms.dto.request.AdminOrganizerUpdateRequest;
import com.eventms.dto.request.OrganizerRegisterRequest;
import com.eventms.dto.response.AdminOrganizerResponse;
import com.eventms.service.AdminOrganizerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Admin-only REST endpoints (ROLE_ADMIN) for full CRUD management of organizers.
 */
@RestController
@RequestMapping("/api/admin/organizers")
public class AdminOrganizerController {

    private final AdminOrganizerService adminOrganizerService;

    public AdminOrganizerController(AdminOrganizerService adminOrganizerService) {
        this.adminOrganizerService = adminOrganizerService;
    }

    @GetMapping
    public ResponseEntity<List<AdminOrganizerResponse>> listOrganizers(
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(adminOrganizerService.listOrganizers(search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminOrganizerResponse> getOrganizer(@PathVariable Long id) {
        return ResponseEntity.ok(adminOrganizerService.getOrganizerById(id));
    }

    @PostMapping
    public ResponseEntity<AdminOrganizerResponse> createOrganizer(
            @Valid @RequestBody OrganizerRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(adminOrganizerService.createOrganizer(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AdminOrganizerResponse> updateOrganizer(
            @PathVariable Long id,
            @Valid @RequestBody AdminOrganizerUpdateRequest request) {
        return ResponseEntity.ok(adminOrganizerService.updateOrganizer(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AdminOrganizerResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdminOrganizerStatusRequest request) {
        return ResponseEntity.ok(adminOrganizerService.updateOrganizerStatus(id, request.getEnabled()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteOrganizer(@PathVariable Long id) {
        adminOrganizerService.deleteOrganizer(id);
        return ResponseEntity.ok(Map.of("message", "Organizer deleted successfully."));
    }
}
