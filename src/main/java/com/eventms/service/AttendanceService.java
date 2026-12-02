package com.eventms.service;

import com.eventms.dto.request.ManualCheckInRequest;
import com.eventms.dto.request.QrScanRequest;
import com.eventms.dto.response.AttendanceSummaryResponse;
import com.eventms.dto.response.CheckInResponse;
import com.eventms.dto.response.DashboardSummaryResponse;
import com.eventms.dto.response.OrganizerEventResponse;
import com.eventms.dto.response.ParticipantResponse;
import com.eventms.entity.Attendance;
import com.eventms.entity.Event;
import com.eventms.entity.QrToken;
import com.eventms.entity.Registration;
import com.eventms.entity.User;
import com.eventms.entity.enums.EventRegistrationStatus;
import com.eventms.entity.enums.RegistrationStatus;
import com.eventms.exception.BadRequestException;
import com.eventms.exception.ResourceNotFoundException;
import com.eventms.repository.AttendanceRepository;
import com.eventms.repository.QrTokenRepository;
import com.eventms.repository.RegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Business logic for QR verification, manual check-in, participant search/filtering,
 * dashboard analytics, and CSV attendance report generation.
 */
@Service
public class AttendanceService {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss");

    private final QrTokenRepository qrTokenRepository;
    private final RegistrationRepository registrationRepository;
    private final AttendanceRepository attendanceRepository;
    private final QrCodeService qrCodeService;
    private final EventService eventService;

    public AttendanceService(
            QrTokenRepository qrTokenRepository,
            RegistrationRepository registrationRepository,
            AttendanceRepository attendanceRepository,
            QrCodeService qrCodeService,
            EventService eventService) {
        this.qrTokenRepository = qrTokenRepository;
        this.registrationRepository = registrationRepository;
        this.attendanceRepository = attendanceRepository;
        this.qrCodeService = qrCodeService;
        this.eventService = eventService;
    }

    @Transactional
    public CheckInResponse scanQrCheckIn(QrScanRequest req, String organizerEmail) {
        User organizer = eventService.findUserOrThrow(organizerEmail);
        String tokenHash = qrCodeService.hashToken(req.getQrToken());

        QrToken qrToken = qrTokenRepository.findByTokenHashAndActiveTrue(tokenHash)
            .orElseThrow(() -> new BadRequestException("Invalid or inactive QR code."));

        Registration registration = qrToken.getRegistration();
        Event event = registration.getEvent();
        eventService.verifyManagementPermission(event, organizer);

        if (req.getEventId() != null && !event.getId().equals(req.getEventId())) {
            throw new BadRequestException(
                "This QR pass belongs to \"" + event.getEventName() + "\", not the selected event."
            );
        }

        return markAttendance(registration, organizer);
    }

    @Transactional
    public CheckInResponse manualCheckIn(ManualCheckInRequest req, String organizerEmail) {
        User organizer = eventService.findUserOrThrow(organizerEmail);
        Event event = eventService.findEventOrThrow(req.getEventId());
        eventService.verifyManagementPermission(event, organizer);

        String identifier = req.getIdentifier().trim();
        Optional<Registration> byCode = registrationRepository
            .findByEventIdAndRegistrationCodeIgnoreCase(event.getId(), identifier);

        Registration registration = byCode
            .or(() -> registrationRepository.findByEventIdAndMobile(event.getId(), identifier))
            .orElseThrow(() -> new ResourceNotFoundException(
                "No participant found in this event for code or mobile: " + identifier
            ));

        return markAttendance(registration, organizer);
    }

    @Transactional(readOnly = true)
    public List<ParticipantResponse> getEventParticipants(
            Long eventId,
            String search,
            String statusFilter,
            String organizerEmail) {
        User organizer = eventService.findUserOrThrow(organizerEmail);
        Event event = eventService.findEventOrThrow(eventId);
        eventService.verifyManagementPermission(event, organizer);

        List<Registration> registrations = registrationRepository.findByEventIdOrderByRegistrationTimeDesc(eventId);
        Map<Long, Attendance> attendanceByRegId = attendanceRepository
            .findByRegistrationEventIdOrderByCheckInTimeDesc(eventId)
            .stream()
            .collect(Collectors.toMap(a -> a.getRegistration().getId(), a -> a, (a, b) -> a));

        String query = (search != null) ? search.trim().toLowerCase() : "";
        String normalizedFilter = (statusFilter != null) ? statusFilter.trim().toUpperCase() : "ALL";

        return registrations.stream()
            .map(reg -> ParticipantResponse.fromEntities(reg, attendanceByRegId.get(reg.getId())))
            .filter(p -> matchesSearch(p, query))
            .filter(p -> matchesStatusFilter(p, normalizedFilter))
            .toList();
    }

    @Transactional(readOnly = true)
    public ParticipantResponse getRegistrationDetails(Long registrationId, String organizerEmail) {
        User organizer = eventService.findUserOrThrow(organizerEmail);
        Registration reg = registrationRepository.findById(registrationId)
            .orElseThrow(() -> new ResourceNotFoundException("Registration not found with ID: " + registrationId));

        eventService.verifyManagementPermission(reg.getEvent(), organizer);
        Attendance attendance = attendanceRepository.findByRegistrationId(reg.getId()).orElse(null);
        return ParticipantResponse.fromEntities(reg, attendance);
    }

    @Transactional(readOnly = true)
    public List<CheckInResponse> getEventAttendance(Long eventId, String organizerEmail) {
        User organizer = eventService.findUserOrThrow(organizerEmail);
        Event event = eventService.findEventOrThrow(eventId);
        eventService.verifyManagementPermission(event, organizer);

        return attendanceRepository.findByRegistrationEventIdOrderByCheckInTimeDesc(eventId)
            .stream()
            .map(a -> CheckInResponse.fromAttendance(a, "Checked in"))
            .toList();
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getEventAttendanceSummary(Long eventId, String organizerEmail) {
        User organizer = eventService.findUserOrThrow(organizerEmail);
        Event event = eventService.findEventOrThrow(eventId);
        eventService.verifyManagementPermission(event, organizer);

        long totalRegistered = registrationRepository.countByEventIdAndRegistrationStatus(
            eventId, RegistrationStatus.CONFIRMED
        );
        long presentCount = attendanceRepository.countByRegistrationEventId(eventId);
        long absentCount = Math.max(0L, totalRegistered - presentCount);
        double pct = calculatePercentage(presentCount, totalRegistered);

        return new AttendanceSummaryResponse(
            event.getId(),
            event.getEventName(),
            event.getCapacity(),
            totalRegistered,
            presentCount,
            absentCount,
            pct
        );
    }

    @Transactional(readOnly = true)
    public String exportEventAttendanceCsv(Long eventId, String organizerEmail) {
        List<ParticipantResponse> participants = getEventParticipants(eventId, null, "ALL", organizerEmail);

        StringBuilder csv = new StringBuilder();
        csv.append("Registration ID,Participant Name,Email,Mobile,Organization,Registration Time,Attendance Status,Check-In Time,Checked In By\n");

        for (ParticipantResponse p : participants) {
            csv.append(csvCell(p.getRegistrationCode())).append(',')
               .append(csvCell(p.getParticipantName())).append(',')
               .append(csvCell(p.getEmail())).append(',')
               .append(csvCell(p.getMobile())).append(',')
               .append(csvCell(p.getOrganization() != null ? p.getOrganization() : "")).append(',')
               .append(csvCell(p.getRegistrationTime() != null ? p.getRegistrationTime().format(TS_FMT) : "")).append(',')
               .append(csvCell(p.getAttendanceStatus())).append(',')
               .append(csvCell(p.getCheckInTime() != null ? p.getCheckInTime().format(TS_FMT) : "")).append(',')
               .append(csvCell(p.getCheckedInByName() != null ? p.getCheckedInByName() : ""))
               .append('\n');
        }
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary(String organizerEmail) {
        List<OrganizerEventResponse> organizerEvents = eventService.getOrganizerEvents(organizerEmail);

        long activeEvents = 0;
        long totalRegistrations = 0;
        long totalPresent = 0;
        List<DashboardSummaryResponse.EventStatsRow> rows = new ArrayList<>();

        for (OrganizerEventResponse evt : organizerEvents) {
            if (EventRegistrationStatus.OPEN.name().equals(evt.getRegistrationStatus())) {
                activeEvents++;
            }
            long registered = evt.getRegisteredCount();
            long present = attendanceRepository.countByRegistrationEventId(evt.getId());
            long absent = Math.max(0L, registered - present);
            double pct = calculatePercentage(present, registered);

            totalRegistrations += registered;
            totalPresent += present;

            rows.add(new DashboardSummaryResponse.EventStatsRow(
                evt.getId(),
                evt.getEventName(),
                evt.getEventDate(),
                evt.getVenue(),
                evt.getRegistrationStatus(),
                evt.getCapacity(),
                registered,
                evt.getAvailableSeats(),
                present,
                absent,
                pct
            ));
        }

        long totalAbsent = Math.max(0L, totalRegistrations - totalPresent);
        double overallPct = calculatePercentage(totalPresent, totalRegistrations);

        return new DashboardSummaryResponse(
            organizerEvents.size(),
            activeEvents,
            totalRegistrations,
            totalPresent,
            totalAbsent,
            overallPct,
            rows
        );
    }

    private CheckInResponse markAttendance(Registration registration, User organizer) {
        if (registration.getRegistrationStatus() != RegistrationStatus.CONFIRMED) {
            throw new BadRequestException("Cannot check in: this registration is cancelled.");
        }

        Optional<Attendance> existing = attendanceRepository.findByRegistrationId(registration.getId());
        if (existing.isPresent()) {
            throw new BadRequestException(
                "Participant already checked in at " + existing.get().getCheckInTime().format(TS_FMT) + "."
            );
        }

        Attendance saved = attendanceRepository.save(new Attendance(registration, organizer));
        return CheckInResponse.fromAttendance(
            saved,
            "Check-in successful! Welcome, " + registration.getParticipantName() + "."
        );
    }

    private boolean matchesSearch(ParticipantResponse p, String query) {
        if (query.isEmpty()) {
            return true;
        }
        return containsIgnoreCase(p.getParticipantName(), query)
            || containsIgnoreCase(p.getRegistrationCode(), query)
            || containsIgnoreCase(p.getMobile(), query)
            || containsIgnoreCase(p.getEmail(), query);
    }

    private boolean matchesStatusFilter(ParticipantResponse p, String filter) {
        if ("PRESENT".equals(filter)) {
            return "PRESENT".equals(p.getAttendanceStatus());
        }
        if ("NOT_CHECKED_IN".equals(filter)) {
            return "NOT_CHECKED_IN".equals(p.getAttendanceStatus());
        }
        return true;
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    private double calculatePercentage(long part, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return Math.round((part * 10000.0) / total) / 100.0;
    }

    private String csvCell(String raw) {
        String value = raw == null ? "" : raw;
        if (!value.isEmpty() && (value.startsWith("=") || value.startsWith("+")
                || value.startsWith("-") || value.startsWith("@"))) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}

