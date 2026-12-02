package com.eventms.service;

import com.eventms.entity.Event;
import com.eventms.entity.Registration;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Sends optional registration confirmation emails with the participant's QR pass attached.
 * Email failures are logged and swallowed so a valid registration is never lost.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailHost;
    private final String fromAddress;
    private final String baseUrl;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.mail.from:noreply@eventms.local}") String fromAddress,
            @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
        this.baseUrl = baseUrl;
    }

    public void sendRegistrationConfirmation(Registration registration, byte[] qrPngBytes) {
        if (mailHost == null || mailHost.isBlank()) {
            log.debug("SMTP mail host is not configured; skipping confirmation email for {}",
                registration.getRegistrationCode());
            return;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.debug("JavaMailSender bean unavailable; skipping email for {}",
                registration.getRegistrationCode());
            return;
        }

        try {
            Event event = registration.getEvent();
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromAddress);
            helper.setTo(registration.getEmail());
            helper.setSubject("Registration Confirmed: " + event.getEventName()
                + " (" + registration.getRegistrationCode() + ")");

            String ticketUrl = baseUrl + "/my-ticket.html?code=" + registration.getRegistrationCode();
            String body = String.format(
                """
                Hello %s,

                Your registration has been confirmed!

                Event: %s
                Date: %s
                Time: %s - %s
                Venue: %s
                Registration Code: %s

                Your QR pass is attached to this email. Please present it at the check-in desk.
                You can also check your ticket status anytime at:
                %s

                Regards,
                EventMS Team
                """,
                registration.getParticipantName(),
                event.getEventName(),
                event.getEventDate(),
                event.getStartTime(),
                event.getEndTime(),
                event.getVenue(),
                registration.getRegistrationCode(),
                ticketUrl
            );

            helper.setText(body, false);
            helper.addAttachment(
                "qr-pass-" + registration.getRegistrationCode() + ".png",
                new ByteArrayResource(qrPngBytes),
                "image/png"
            );

            mailSender.send(message);
            log.info("Confirmation email sent for registration {}", registration.getRegistrationCode());
        } catch (Exception ex) {
            log.warn("Could not send confirmation email for {} (registration remains valid): {}",
                registration.getRegistrationCode(), ex.getMessage());
        }
    }
}

