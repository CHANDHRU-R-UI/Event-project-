package com.eventms.controller;

import com.eventms.dto.request.FeedbackRequest;
import com.eventms.dto.response.FeedbackResponse;
import com.eventms.dto.response.FeedbackSummaryResponse;
import com.eventms.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Handles public feedback submission and organizer-only feedback summaries.
 */
@RestController
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping("/api/public/feedback")
    public ResponseEntity<FeedbackResponse> submitFeedback(@Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.submitFeedback(request));
    }

    @GetMapping("/api/events/{id}/feedback")
    public ResponseEntity<FeedbackSummaryResponse> getEventFeedback(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(feedbackService.getEventFeedback(id, authentication.getName()));
    }
}

