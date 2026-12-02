package com.eventms.controller;

import com.eventms.dto.request.EventRequest;
import com.eventms.dto.request.EventStatusRequest;
import com.eventms.dto.response.OrganizerEventResponse;
import com.eventms.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Organizer-only REST endpoints for creating, viewing, updating,
 * and toggling registration status of events.
 */
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    public ResponseEntity<OrganizerEventResponse> createEvent(
            @Valid @RequestBody EventRequest request,
            Authentication authentication) {
        OrganizerEventResponse created = eventService.createEvent(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<OrganizerEventResponse>> listMyEvents(Authentication authentication) {
        return ResponseEntity.ok(eventService.getOrganizerEvents(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizerEventResponse> getEvent(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(eventService.getOrganizerEventById(id, authentication.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrganizerEventResponse> updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(eventService.updateEvent(id, request, authentication.getName()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<OrganizerEventResponse> updateEventStatus(
            @PathVariable Long id,
            @Valid @RequestBody EventStatusRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(eventService.updateEventStatus(id, request, authentication.getName()));
    }
}

