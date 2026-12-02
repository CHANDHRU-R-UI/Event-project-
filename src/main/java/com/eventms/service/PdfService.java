package com.eventms.service;

import com.eventms.entity.Attendance;
import com.eventms.entity.Event;
import com.eventms.entity.Registration;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

/**
 * Generates downloadable PDF QR passes and participation certificates using OpenPDF.
 */
@Service
public class PdfService {

    private static final Color PRIMARY = new Color(37, 99, 235);
    private static final Color DARK_TEXT = new Color(15, 23, 42);
    private static final Color MUTED_TEXT = new Color(100, 116, 139);
    private static final Color BORDER_GRAY = new Color(203, 213, 225);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public byte[] generateQrPassPdf(Registration registration, byte[] qrPngBytes) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A5, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Event event = registration.getEvent();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, PRIMARY);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, DARK_TEXT);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, MUTED_TEXT);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 11, DARK_TEXT);
            Font codeFont = FontFactory.getFont(FontFactory.COURIER_BOLD, 14, PRIMARY);

            Paragraph brand = new Paragraph("EventMS Official Entry Pass", brandFont);
            brand.setAlignment(Element.ALIGN_CENTER);
            brand.setSpacingAfter(6f);
            document.add(brand);

            Paragraph eventTitle = new Paragraph(event.getEventName(), titleFont);
            eventTitle.setAlignment(Element.ALIGN_CENTER);
            eventTitle.setSpacingAfter(14f);
            document.add(eventTitle);

            Image qrImage = Image.getInstance(qrPngBytes);
            qrImage.scaleToFit(170, 170);
            qrImage.setAlignment(Element.ALIGN_CENTER);
            document.add(qrImage);

            Paragraph codePara = new Paragraph(registration.getRegistrationCode(), codeFont);
            codePara.setAlignment(Element.ALIGN_CENTER);
            codePara.setSpacingBefore(6f);
            codePara.setSpacingAfter(16f);
            document.add(codePara);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{34f, 66f});

            addRow(table, "Participant", registration.getParticipantName(), labelFont, valueFont);
            if (registration.getOrganization() != null && !registration.getOrganization().isBlank()) {
                addRow(table, "Organization", registration.getOrganization(), labelFont, valueFont);
            }
            addRow(table, "Date", event.getEventDate().format(DATE_FMT), labelFont, valueFont);
            addRow(table, "Time",
                event.getStartTime().format(TIME_FMT) + " - " + event.getEndTime().format(TIME_FMT),
                labelFont, valueFont);
            addRow(table, "Venue", event.getVenue(), labelFont, valueFont);
            addRow(table, "Status", registration.getRegistrationStatus().name(), labelFont, valueFont);

            document.add(table);

            Paragraph note = new Paragraph(
                "Present this QR pass at the event check-in counter. Do not share your QR pass with others.",
                FontFactory.getFont(FontFactory.HELVETICA, 9, MUTED_TEXT)
            );
            note.setAlignment(Element.ALIGN_CENTER);
            note.setSpacingBefore(14f);
            document.add(note);

            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException("Failed to generate PDF QR pass", ex);
        }
    }

    public byte[] generateCertificatePdf(Registration registration, Attendance attendance) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 56, 56, 56, 56);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            // Decorative double border around the certificate
            PdfContentByte canvas = writer.getDirectContent();
            Rectangle page = document.getPageSize();
            canvas.setColorStroke(PRIMARY);
            canvas.setLineWidth(3f);
            canvas.rectangle(24, 24, page.getWidth() - 48, page.getHeight() - 48);
            canvas.stroke();

            canvas.setColorStroke(BORDER_GRAY);
            canvas.setLineWidth(1f);
            canvas.rectangle(32, 32, page.getWidth() - 64, page.getHeight() - 64);
            canvas.stroke();

            Event event = registration.getEvent();

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, PRIMARY);
            Font titleFont = FontFactory.getFont(FontFactory.TIMES_BOLD, 34, DARK_TEXT);
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 14, MUTED_TEXT);
            Font nameFont = FontFactory.getFont(FontFactory.TIMES_BOLDITALIC, 30, PRIMARY);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 14, DARK_TEXT);
            Font eventFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, DARK_TEXT);
            Font footerFont = FontFactory.getFont(FontFactory.HELVETICA, 10, MUTED_TEXT);

            Paragraph orgHeader = new Paragraph("EVENTMS • CERTIFICATE OF PARTICIPATION", headerFont);
            orgHeader.setAlignment(Element.ALIGN_CENTER);
            orgHeader.setSpacingBefore(20f);
            orgHeader.setSpacingAfter(14f);
            document.add(orgHeader);

            Paragraph title = new Paragraph("Certificate of Participation", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(22f);
            document.add(title);

            Paragraph presentedTo = new Paragraph("This is proudly presented to", subFont);
            presentedTo.setAlignment(Element.ALIGN_CENTER);
            presentedTo.setSpacingAfter(12f);
            document.add(presentedTo);

            Paragraph participantName = new Paragraph(registration.getParticipantName(), nameFont);
            participantName.setAlignment(Element.ALIGN_CENTER);
            participantName.setSpacingAfter(14f);
            document.add(participantName);

            Paragraph forAttending = new Paragraph(
                "for actively attending and completing verification for the event",
                bodyFont
            );
            forAttending.setAlignment(Element.ALIGN_CENTER);
            forAttending.setSpacingAfter(12f);
            document.add(forAttending);

            Paragraph eventName = new Paragraph(event.getEventName(), eventFont);
            eventName.setAlignment(Element.ALIGN_CENTER);
            eventName.setSpacingAfter(10f);
            document.add(eventName);

            Paragraph eventDetails = new Paragraph(
                "Held on " + event.getEventDate().format(DATE_FMT) + " at " + event.getVenue(),
                subFont
            );
            eventDetails.setAlignment(Element.ALIGN_CENTER);
            eventDetails.setSpacingAfter(36f);
            document.add(eventDetails);

            Paragraph footer = new Paragraph(
                "Registration Code: " + registration.getRegistrationCode()
                    + "   |   Checked in on: " + attendance.getCheckInTime().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")),
                footerFont
            );
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException("Failed to generate PDF certificate", ex);
        }
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setPadding(6f);
        c1.setBorderColor(BORDER_GRAY);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(value, valueFont));
        c2.setPadding(6f);
        c2.setBorderColor(BORDER_GRAY);
        table.addCell(c2);
    }
}

