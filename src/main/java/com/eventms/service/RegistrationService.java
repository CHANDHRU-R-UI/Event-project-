package com.eventms.service;

import com.eventms.dto.request.RegistrationRequest;
import com.eventms.dto.request.ReissueQrRequest;
import com.eventms.dto.response.PublicTicketResponse;
import com.eventms.dto.response.RegistrationSuccessResponse;
import com.eventms.entity.Attendance;
import com.eventms.entity.Event;
import com.eventms.entity.QrToken;
import com.eventms.entity.Registration;
import com.eventms.entity.enums.EventRegistrationStatus;
import com.eventms.entity.enums.RegistrationStatus;
import com.eventms.exception.BadRequestException;
import com.eventms.exception.ResourceNotFoundException;
import com.eventms.repository.AttendanceRepository;
import com.eventms.repository.EventRepository;
import com.eventms.repository.FeedbackRepository;
import com.eventms.repository.QrTokenRepository;
import com.eventms.repository.RegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Optional;

/**
 * Handles student event registration, capacity enforcement under concurrency,
 * duplicate prevention, QR token issuance, ticket lookup, and certificate generation.
 */
@Service
public class RegistrationService {

    private static final String CODE_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private final SecureRandom secureRandom = new SecureRandom();

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final QrTokenRepository qrTokenRepository;
    private final AttendanceRepository attendanceRepository;
    private final FeedbackRepository feedbackRepository;
    private final QrCodeService qrCodeService;
    private final EmailService emailService;
    private final PdfService pdfService;

    public RegistrationService(
            EventRepository eventRepository,
            RegistrationRepository registrationRepository,
            QrTokenRepository qrTokenRepository,
            AttendanceRepository attendanceRepository,
            FeedbackRepository feedbackRepository,
            QrCodeService qrCodeService,
            EmailService emailService,
            PdfService pdfService) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.qrTokenRepository = qrTokenRepository;
        this.attendanceRepository = attendanceRepository;
        this.feedbackRepository = feedbackRepository;
        this.qrCodeService = qrCodeService;
        this.emailService = emailService;
        this.pdfService = pdfService;
    }

    /**
     * Registers a participant using a pessimistic write lock on the Event row
     * so simultaneous requests cannot exceed capacity.
     */
    @Transactional
    public RegistrationSuccessResponse registerForEvent(Long eventId, RegistrationRequest req) {
        Event event = eventRepository.findByIdForUpdate(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + eventId));

        if (event.getRegistrationStatus() == EventRegistrationStatus.CLOSED) {
            throw new BadRequestException("Registration for this event is currently closed.");
        }
        if (event.getRegistrationStatus() == EventRegistrationStatus.FULL) {
            throw new BadRequestException("This event is already at full capacity.");
        }

        String normalizedEmail = req.getEmail().trim().toLowerCase();
        String normalizedMobile = req.getMobile().trim();
        String normalizedName = req.getFullName().trim();
        String normalizedOrg = (req.getOrganization() != null && !req.getOrganization().isBlank())
            ? req.getOrganization().trim()
            : null;

        if (registrationRepository.existsByEventIdAndEmailIgnoreCase(eventId, normalizedEmail)) {
            throw new BadRequestException("This email address is already registered for this event.");
        }
        if (registrationRepository.existsByEventIdAndMobile(eventId, normalizedMobile)) {
            throw new BadRequestException("This mobile number is already registered for this event.");
        }

        long confirmedCount = registrationRepository.countByEventIdAndRegistrationStatus(
            eventId, RegistrationStatus.CONFIRMED
        );
        if (confirmedCount >= event.getCapacity()) {
            event.setRegistrationStatus(EventRegistrationStatus.FULL);
            eventRepository.save(event);
            throw new BadRequestException("This event is already at full capacity.");
        }

        Registration registration = new Registration();
        registration.setRegistrationCode(generateUniqueRegistrationCode());
        registration.setParticipantName(normalizedName);
        registration.setEmail(normalizedEmail);
        registration.setMobile(normalizedMobile);
        registration.setOrganization(normalizedOrg);
        registration.setEvent(event);
        registration.setRegistrationStatus(RegistrationStatus.CONFIRMED);

        Registration savedRegistration = registrationRepository.save(registration);

        String rawToken = generateUniqueRawToken();
        String tokenHash = qrCodeService.hashToken(rawToken);
        QrToken qrToken = new QrToken(savedRegistration, tokenHash);
        qrTokenRepository.save(qrToken);

        if (confirmedCount + 1 >= event.getCapacity()) {
            event.setRegistrationStatus(EventRegistrationStatus.FULL);
            eventRepository.save(event);
        }

        byte[] qrPngBytes = qrCodeService.generateQrPngBytes(rawToken);
        String qrImageBase64 = qrCodeService.toBase64DataUrl(qrPngBytes);

        // Send confirmation email without failing the transaction if SMTP is unavailable
        emailService.sendRegistrationConfirmation(savedRegistration, qrPngBytes);

        return buildSuccessResponse(savedRegistration, rawToken, qrImageBase64);
    }

    @Transactional(readOnly = true)
    public PublicTicketResponse getPublicTicket(String registrationCode) {
        Registration reg = findByCodeOrThrow(registrationCode);
        Event event = reg.getEvent();
        Optional<Attendance> attendanceOpt = attendanceRepository.findByRegistrationId(reg.getId());
        boolean feedbackSubmitted = feedbackRepository.existsByRegistrationId(reg.getId());

        String attendanceStatus = attendanceOpt.isPresent() ? "PRESENT" : "NOT_CHECKED_IN";
        boolean certificateEligible = reg.getRegistrationStatus() == RegistrationStatus.CONFIRMED
            && attendanceOpt.isPresent();

        return new PublicTicketResponse(
            reg.getRegistrationCode(),
            reg.getParticipantName(),
            maskEmail(reg.getEmail()),
            maskMobile(reg.getMobile()),
            reg.getOrganization(),
            event.getId(),
            event.getEventName(),
            event.getEventDate(),
            event.getStartTime(),
            event.getEndTime(),
            event.getVenue(),
            reg.getRegistrationStatus().name(),
            reg.getRegistrationTime(),
            attendanceStatus,
            attendanceOpt.map(Attendance::getCheckInTime).orElse(null),
            certificateEligible,
            feedbackSubmitted
        );
    }

    /**
     * Re-issues a fresh QR pass after verifying the participant's email or mobile,
     * replacing the previous token hash so only one active QR token exists per registration.
     */
    @Transactional
    public RegistrationSuccessResponse reissueQrPass(String registrationCode, ReissueQrRequest req) {
        Registration reg = findByCodeOrThrow(registrationCode);

        if (reg.getRegistrationStatus() != RegistrationStatus.CONFIRMED) {
            throw new BadRequestException("Cannot issue a QR pass for a cancelled registration.");
        }
        if (attendanceRepository.existsByRegistrationId(reg.getId())) {
            throw new BadRequestException("You are already checked in for this event.");
        }

        String verification = req.getVerification().trim();
        boolean matchesEmail = reg.getEmail().equalsIgnoreCase(verification);
        boolean matchesMobile = reg.getMobile().equals(verification);
        if (!matchesEmail && !matchesMobile) {
            throw new BadRequestException("Verification failed. Enter the email or mobile used during registration.");
        }

        String newRawToken = generateUniqueRawToken();
        String newTokenHash = qrCodeService.hashToken(newRawToken);

        QrToken qrToken = qrTokenRepository.findByRegistrationId(reg.getId())
            .orElseGet(() -> new QrToken(reg, newTokenHash));
        qrToken.setTokenHash(newTokenHash);
        qrToken.setActive(true);
        qrTokenRepository.save(qrToken);

        byte[] qrPngBytes = qrCodeService.generateQrPngBytes(newRawToken);
        return buildSuccessResponse(reg, newRawToken, qrCodeService.toBase64DataUrl(qrPngBytes));
    }

    @Transactional(readOnly = true)
    public byte[] generatePassPdf(String registrationCode, String rawToken) {
        Registration reg = findByCodeOrThrow(registrationCode);
        QrToken stored = qrTokenRepository.findByRegistrationId(reg.getId())
            .orElseThrow(() -> new ResourceNotFoundException("QR token not found for this registration."));

        String providedHash = qrCodeService.hashToken(rawToken);
        if (!stored.isActive() || !stored.getTokenHash().equals(providedHash)) {
            throw new BadRequestException("QR token does not match the active pass for this registration.");
        }

        byte[] qrPng = qrCodeService.generateQrPngBytes(rawToken);
        return pdfService.generateQrPassPdf(reg, qrPng);
    }

    @Transactional(readOnly = true)
    public byte[] generateCertificatePdf(String registrationCode) {
        Registration reg = findByCodeOrThrow(registrationCode);
        if (reg.getRegistrationStatus() != RegistrationStatus.CONFIRMED) {
            throw new BadRequestException("Certificate unavailable for cancelled registrations.");
        }

        Attendance attendance = attendanceRepository.findByRegistrationId(reg.getId())
            .orElseThrow(() -> new BadRequestException(
                "Certificates are only available after check-in is marked PRESENT."
            ));

        return pdfService.generateCertificatePdf(reg, attendance);
    }

    public Registration findByCodeOrThrow(String registrationCode) {
        String normalized = registrationCode == null ? "" : registrationCode.trim().toUpperCase();
        return registrationRepository.findByRegistrationCodeIgnoreCase(normalized)
            .orElseThrow(() -> new ResourceNotFoundException(
                "No registration found with code: " + normalized
            ));
    }

    private String generateUniqueRegistrationCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("REG-");
            for (int i = 0; i < 10; i++) {
                sb.append(CODE_CHARS.charAt(secureRandom.nextInt(CODE_CHARS.length())));
            }
            String candidate = sb.toString();
            if (!registrationRepository.existsByRegistrationCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate unique registration code");
    }

    private String generateUniqueRawToken() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String raw = qrCodeService.generateRawToken();
            String hash = qrCodeService.hashToken(raw);
            if (!qrTokenRepository.existsByTokenHash(hash)) {
                return raw;
            }
        }
        throw new IllegalStateException("Could not generate unique QR token");
    }

    private RegistrationSuccessResponse buildSuccessResponse(
            Registration reg,
            String rawToken,
            String qrImageBase64) {
        Event evt = reg.getEvent();
        return new RegistrationSuccessResponse(
            reg.getRegistrationCode(),
            reg.getParticipantName(),
            reg.getEmail(),
            reg.getMobile(),
            reg.getOrganization(),
            evt.getId(),
            evt.getEventName(),
            evt.getEventDate(),
            evt.getStartTime(),
            evt.getEndTime(),
            evt.getVenue(),
            reg.getRegistrationTime(),
            rawToken,
            qrImageBase64
        );
    }

    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return "***" + (atIndex >= 0 ? email.substring(atIndex) : "");
        }
        return email.charAt(0) + "***" + email.substring(atIndex);
    }

    private String maskMobile(String mobile) {
        if (mobile.length() <= 4) {
            return "****";
        }
        return "*".repeat(mobile.length() - 4) + mobile.substring(mobile.length() - 4);
    }
}

