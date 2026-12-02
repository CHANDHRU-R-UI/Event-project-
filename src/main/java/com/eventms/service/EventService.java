package com.eventms.service;

import com.eventms.dto.request.EventRequest;
import com.eventms.dto.request.EventStatusRequest;
import com.eventms.dto.response.OrganizerEventResponse;
import com.eventms.dto.response.PublicEventResponse;
import com.eventms.entity.Event;
import com.eventms.entity.User;
import com.eventms.entity.enums.EventRegistrationStatus;
import com.eventms.entity.enums.RegistrationStatus;
import com.eventms.entity.enums.Role;
import com.eventms.exception.BadRequestException;
import com.eventms.exception.ResourceNotFoundException;
import com.eventms.repository.EventRepository;
import com.eventms.repository.RegistrationRepository;
import com.eventms.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;

/**
 * Business logic for creating, updating, toggling, and querying events.
 */
@Service
public class EventService {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;

    public EventService(
            EventRepository eventRepository,
            RegistrationRepository registrationRepository,
            UserRepository userRepository) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<PublicEventResponse> getPublicEvents() {
        return eventRepository.findAllByOrderByEventDateAscStartTimeAsc()
            .stream()
            .map(evt -> PublicEventResponse.fromEntity(evt, countConfirmedRegistrations(evt.getId())))
            .toList();
    }

    @Transactional(readOnly = true)
    public PublicEventResponse getPublicEventById(Long eventId) {
        Event evt = findEventOrThrow(eventId);
        return PublicEventResponse.fromEntity(evt, countConfirmedRegistrations(evt.getId()));
    }

    @Transactional(readOnly = true)
    public List<OrganizerEventResponse> getOrganizerEvents(String userEmail) {
        User currentUser = findUserOrThrow(userEmail);
        List<Event> events = (currentUser.getRole() == Role.ROLE_ADMIN)
            ? eventRepository.findAllByOrderByEventDateAscStartTimeAsc()
            : eventRepository.findByCreatedByIdOrderByEventDateAscStartTimeAsc(currentUser.getId());

        return events.stream()
            .map(evt -> OrganizerEventResponse.fromEntity(evt, countConfirmedRegistrations(evt.getId())))
            .toList();
    }

    @Transactional(readOnly = true)
    public OrganizerEventResponse getOrganizerEventById(Long eventId, String userEmail) {
        User currentUser = findUserOrThrow(userEmail);
        Event evt = findEventOrThrow(eventId);
        verifyManagementPermission(evt, currentUser);
        return OrganizerEventResponse.fromEntity(evt, countConfirmedRegistrations(evt.getId()));
    }

    @Transactional
    public OrganizerEventResponse createEvent(EventRequest req, String userEmail) {
        ensureEndAfterStart(req.getStartTime(), req.getEndTime());
        User organizer = findUserOrThrow(userEmail);

        Event evt = new Event();
        copyDetailsToEvent(evt, req);
        evt.setRegistrationStatus(EventRegistrationStatus.OPEN);
        evt.setCreatedBy(organizer);

        Event saved = eventRepository.save(evt);
        return OrganizerEventResponse.fromEntity(saved, 0L);
    }

    @Transactional
    public OrganizerEventResponse updateEvent(Long eventId, EventRequest req, String userEmail) {
        ensureEndAfterStart(req.getStartTime(), req.getEndTime());
        User currentUser = findUserOrThrow(userEmail);
        Event evt = findEventOrThrow(eventId);
        verifyManagementPermission(evt, currentUser);

        long registered = countConfirmedRegistrations(eventId);
        if (req.getCapacity() < registered) {
            throw new BadRequestException(
                "Capacity cannot be lower than already confirmed registrations (" + registered + ")."
            );
        }

        copyDetailsToEvent(evt, req);

        if (registered >= evt.getCapacity()) {
            evt.setRegistrationStatus(EventRegistrationStatus.FULL);
        } else if (evt.getRegistrationStatus() == EventRegistrationStatus.FULL) {
            evt.setRegistrationStatus(EventRegistrationStatus.OPEN);
        }

        Event updated = eventRepository.save(evt);
        return OrganizerEventResponse.fromEntity(updated, registered);
    }

    @Transactional
    public OrganizerEventResponse updateEventStatus(
            Long eventId,
            EventStatusRequest req,
            String userEmail) {

        User currentUser = findUserOrThrow(userEmail);
        Event evt = findEventOrThrow(eventId);
        verifyManagementPermission(evt, currentUser);

        long registered = countConfirmedRegistrations(eventId);
        EventRegistrationStatus newStatus = req.getRegistrationStatus();

        if (newStatus == EventRegistrationStatus.OPEN && registered >= evt.getCapacity()) {
            throw new BadRequestException(
                "Cannot reopen registration while the event is at full capacity."
            );
        }

        if (newStatus == EventRegistrationStatus.FULL && registered < evt.getCapacity()) {
            throw new BadRequestException(
                "Use CLOSED to pause registration manually; FULL is applied automatically when seats run out."
            );
        }

        evt.setRegistrationStatus(newStatus);
        Event updated = eventRepository.save(evt);
        return OrganizerEventResponse.fromEntity(updated, registered);
    }

    public Event findEventOrThrow(Long eventId) {
        return eventRepository.findById(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + eventId));
    }

    public User findUserOrThrow(String email) {
        return userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("Organizer account not found: " + email));
    }

    public void verifyManagementPermission(Event evt, User user) {
        boolean isAdmin = user.getRole() == Role.ROLE_ADMIN;
        boolean isOwner = evt.getCreatedBy() != null && evt.getCreatedBy().getId().equals(user.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("You do not have permission to manage this event.");
        }
    }

    private long countConfirmedRegistrations(Long eventId) {
        return registrationRepository.countByEventIdAndRegistrationStatus(
            eventId, RegistrationStatus.CONFIRMED
        );
    }

    private void ensureEndAfterStart(LocalTime startTime, LocalTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new BadRequestException("Event end time must be after start time.");
        }
    }

    private void copyDetailsToEvent(Event evt, EventRequest req) {
        evt.setEventName(req.getEventName().trim());
        evt.setDescription(req.getDescription().trim());
        evt.setEventDate(req.getEventDate());
        evt.setStartTime(req.getStartTime());
        evt.setEndTime(req.getEndTime());
        evt.setVenue(req.getVenue().trim());
        evt.setCapacity(req.getCapacity());
    }
}

