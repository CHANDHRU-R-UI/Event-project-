package com.eventms.controller;

import com.eventms.dto.response.PublicEventResponse;
import com.eventms.service.EventService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public REST endpoints allowing students to browse upcoming events
 * without logging in.
 */
@RestController
public class PublicCatalogController {

    private final EventService eventService;

    public PublicCatalogController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/api/public/events")
    public ResponseEntity<List<PublicEventResponse>> listAvailableEvents() {
        return ResponseEntity.ok(eventService.getPublicEvents());
    }

    @GetMapping("/api/public/events/{id}")
    public ResponseEntity<PublicEventResponse> viewEventSummary(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getPublicEventById(id));
    }
}

