package com.eventms.service;

import com.eventms.dto.request.FeedbackRequest;
import com.eventms.dto.response.FeedbackResponse;
import com.eventms.dto.response.FeedbackSummaryResponse;
import com.eventms.entity.Event;
import com.eventms.entity.Feedback;
import com.eventms.entity.Registration;
import com.eventms.entity.User;
import com.eventms.entity.enums.RegistrationStatus;
import com.eventms.exception.BadRequestException;
import com.eventms.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for collecting participant feedback and providing
 * organizer feedback summaries.
 */
@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final RegistrationService registrationService;
    private final EventService eventService;

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            RegistrationService registrationService,
            EventService eventService) {
        this.feedbackRepository = feedbackRepository;
        this.registrationService = registrationService;
        this.eventService = eventService;
    }

    @Transactional
    public FeedbackResponse submitFeedback(FeedbackRequest req) {
        Registration reg = registrationService.findByCodeOrThrow(req.getRegistrationCode());

        if (reg.getRegistrationStatus() != RegistrationStatus.CONFIRMED) {
            throw new BadRequestException("Feedback cannot be submitted for a cancelled registration.");
        }
        if (feedbackRepository.existsByRegistrationId(reg.getId())) {
            throw new BadRequestException("Feedback has already been submitted for this registration.");
        }

        String comments = (req.getComments() != null && !req.getComments().isBlank())
            ? req.getComments().trim()
            : null;

        Feedback feedback = new Feedback(reg, req.getRating(), comments);
        Feedback saved = feedbackRepository.save(feedback);
        return FeedbackResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public FeedbackSummaryResponse getEventFeedback(Long eventId, String organizerEmail) {
        User organizer = eventService.findUserOrThrow(organizerEmail);
        Event event = eventService.findEventOrThrow(eventId);
        eventService.verifyManagementPermission(event, organizer);

        List<FeedbackResponse> items = feedbackRepository
            .findByRegistrationEventIdOrderBySubmittedAtDesc(eventId)
            .stream()
            .map(FeedbackResponse::fromEntity)
            .toList();

        double average = items.isEmpty()
            ? 0.0
            : Math.round(items.stream().mapToInt(FeedbackResponse::getRating).average().orElse(0.0) * 100.0) / 100.0;

        return new FeedbackSummaryResponse(
            event.getId(),
            event.getEventName(),
            items.size(),
            average,
            items
        );
    }
}

