/**
 * Handles ticket lookup, QR re-issuance, certificate download, and feedback on my-ticket.html.
 */
document.addEventListener("DOMContentLoaded", () => {
    const lookupForm = document.getElementById("ticket-lookup-form");
    const codeInput = document.getElementById("lookup-code");
    const initialCode = UI.getQueryParam("code");

    let currentCode = null;
    let currentPass = null;

    if (initialCode) {
        codeInput.value = initialCode;
        loadTicket(initialCode);
    }

    lookupForm.addEventListener("submit", (e) => {
        e.preventDefault();
        const code = codeInput.value.trim().toUpperCase();
        if (code) {
            loadTicket(code);
        }
    });

    document.getElementById("reissue-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        if (!currentCode) return;
        UI.hideAlert("ticket-alert");
        const verification = document.getElementById("reissue-verification").value.trim();

        try {
            const pass = await ApiClient.post(
                `/api/public/registrations/${encodeURIComponent(currentCode)}/reissue-qr`,
                { verification }
            );
            sessionStorage.setItem(`eventms_pass_${pass.registrationCode}`, JSON.stringify(pass));
            currentPass = pass;
            renderQrPass(pass);
            UI.showAlert("ticket-alert", "A fresh QR pass has been generated and activated for your registration.", "success");
        } catch (err) {
            UI.showAlert("ticket-alert", err.message || "Verification failed.", "error");
        }
    });

    document.getElementById("ticket-download-png").addEventListener("click", () => {
        if (!currentPass) return;
        const a = document.createElement("a");
        a.href = currentPass.qrImageBase64;
        a.download = `qr-pass-${currentPass.registrationCode}.png`;
        a.click();
    });

    document.getElementById("ticket-download-pdf").addEventListener("click", async () => {
        if (!currentPass) return;
        try {
            await ApiClient.downloadFile(
                `/api/public/registrations/${encodeURIComponent(currentPass.registrationCode)}/pass-pdf`,
                {
                    method: "POST",
                    body: JSON.stringify({ qrToken: currentPass.qrToken })
                },
                `qr-pass-${currentPass.registrationCode}.pdf`
            );
        } catch (err) {
            UI.showAlert("ticket-alert", err.message || "Could not download PDF pass.", "error");
        }
    });

    document.getElementById("download-cert-btn").addEventListener("click", async () => {
        if (!currentCode) return;
        try {
            await ApiClient.downloadFile(
                `/api/public/registrations/${encodeURIComponent(currentCode)}/certificate`,
                { method: "GET" },
                `certificate-${currentCode}.pdf`
            );
        } catch (err) {
            UI.showAlert("ticket-alert", err.message || "Could not download certificate.", "error");
        }
    });

    document.getElementById("feedback-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        if (!currentCode) return;
        UI.hideAlert("feedback-alert");

        const rating = Number(document.getElementById("feedback-rating").value);
        const comments = document.getElementById("feedback-comments").value.trim();

        try {
            await ApiClient.post("/api/public/feedback", {
                registrationCode: currentCode,
                rating,
                comments
            });
            UI.showAlert("feedback-alert", "Thank you! Your feedback has been submitted.", "success");
            document.getElementById("feedback-form").classList.add("hidden");
        } catch (err) {
            UI.showAlert("feedback-alert", err.message || "Could not submit feedback.", "error");
        }
    });

    async function loadTicket(code) {
        UI.hideAlert("ticket-alert");
        UI.hideAlert("feedback-alert");
        document.getElementById("ticket-result-card").classList.add("hidden");

        try {
            const ticket = await ApiClient.get(`/api/public/registrations/${encodeURIComponent(code)}/ticket`);
            currentCode = ticket.registrationCode;

            document.getElementById("ticket-event-name").textContent = ticket.eventName;
            document.getElementById("ticket-code-display").textContent = ticket.registrationCode;
            document.getElementById("ticket-badges").innerHTML =
                UI.statusBadge(ticket.registrationStatus) + " " + UI.statusBadge(ticket.attendanceStatus);

            document.getElementById("ticket-details").innerHTML = `
                <div class="detail-item"><div class="label">Participant</div><div class="value">${UI.escapeHtml(ticket.participantName)}</div></div>
                <div class="detail-item"><div class="label">Email</div><div class="value">${UI.escapeHtml(ticket.maskedEmail)}</div></div>
                <div class="detail-item"><div class="label">Mobile</div><div class="value">${UI.escapeHtml(ticket.maskedMobile)}</div></div>
                <div class="detail-item"><div class="label">Date &amp; Time</div><div class="value">${UI.escapeHtml(UI.formatDate(ticket.eventDate))} (${UI.escapeHtml(UI.formatTime(ticket.startTime))} - ${UI.escapeHtml(UI.formatTime(ticket.endTime))})</div></div>
                <div class="detail-item"><div class="label">Venue</div><div class="value">${UI.escapeHtml(ticket.venue)}</div></div>
                <div class="detail-item"><div class="label">Check-In Time</div><div class="value">${UI.escapeHtml(UI.formatDateTime(ticket.checkInTime))}</div></div>
            `;

            const cachedRaw = sessionStorage.getItem(`eventms_pass_${ticket.registrationCode}`);
            currentPass = cachedRaw ? JSON.parse(cachedRaw) : null;

            const qrSection = document.getElementById("ticket-qr-section");
            const reissueSection = document.getElementById("reissue-section");

            if (ticket.attendanceStatus === "PRESENT") {
                qrSection.classList.add("hidden");
                reissueSection.classList.add("hidden");
            } else if (currentPass && currentPass.qrImageBase64) {
                renderQrPass(currentPass);
                reissueSection.classList.add("hidden");
            } else {
                qrSection.classList.add("hidden");
                reissueSection.classList.remove("hidden");
            }

            const certSection = document.getElementById("certificate-section");
            if (ticket.certificateEligible) {
                certSection.classList.remove("hidden");
            } else {
                certSection.classList.add("hidden");
            }

            const feedbackSection = document.getElementById("feedback-section");
            const feedbackForm = document.getElementById("feedback-form");
            feedbackSection.classList.remove("hidden");
            if (ticket.feedbackSubmitted) {
                feedbackForm.classList.add("hidden");
                UI.showAlert("feedback-alert", "You have already submitted feedback for this event. Thank you!", "info");
            } else {
                feedbackForm.classList.remove("hidden");
            }

            document.getElementById("ticket-result-card").classList.remove("hidden");
        } catch (err) {
            UI.showAlert("ticket-alert", err.message || "Ticket not found.", "error");
        }
    }

    function renderQrPass(pass) {
        document.getElementById("ticket-qr-img").src = pass.qrImageBase64;
        document.getElementById("ticket-qr-section").classList.remove("hidden");
        document.getElementById("reissue-section").classList.add("hidden");
    }
});

