/**
 * Handles student registration (registration.html) and digital QR pass display (registration-success.html).
 */
document.addEventListener("DOMContentLoaded", () => {
    if (document.getElementById("registration-form")) {
        initRegistrationForm();
    }
    if (document.getElementById("pass-card")) {
        initRegistrationSuccessPage();
    }
});

async function initRegistrationForm() {
    const eventSelect = document.getElementById("eventId");
    const infoBox = document.getElementById("selected-event-info");
    const form = document.getElementById("registration-form");
    const submitBtn = document.getElementById("reg-submit-btn");
    const preselectedId = UI.getQueryParam("eventId");

    let eventsMap = new Map();

    const updateSelectedInfo = () => {
        const evt = eventsMap.get(eventSelect.value);
        if (!evt) {
            infoBox.textContent = "";
            return;
        }
        infoBox.textContent = `${UI.formatDate(evt.eventDate)} | ${UI.formatTime(evt.startTime)}-${UI.formatTime(evt.endTime)} | ${evt.venue} | ${evt.availableSeats} seats left`;
    };

    try {
        const events = await ApiClient.get("/api/public/events");
        const openEvents = events.filter(e => e.registrationStatus === "OPEN" && e.availableSeats > 0);

        if (openEvents.length === 0) {
            eventSelect.innerHTML = `<option value="">No open events available</option>`;
            submitBtn.disabled = true;
            UI.showAlert("reg-alert", "There are currently no events open for registration.", "warning");
        } else {
            eventSelect.innerHTML = `<option value="">-- Choose an Event --</option>` +
                openEvents.map(e => {
                    eventsMap.set(String(e.id), e);
                    return `<option value="${e.id}">${UI.escapeHtml(e.eventName)} (${e.availableSeats} seats left)</option>`;
                }).join("");

            if (preselectedId && eventsMap.has(String(preselectedId))) {
                eventSelect.value = String(preselectedId);
            } else if (preselectedId) {
                UI.showAlert("reg-alert", "The selected event is either full, closed, or unavailable.", "warning");
            }
            updateSelectedInfo();
        }
    } catch (err) {
        UI.showAlert("reg-alert", err.message || "Failed to load events.", "error");
        submitBtn.disabled = true;
    }

    eventSelect.addEventListener("change", updateSelectedInfo);

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        UI.hideAlert("reg-alert");
        clearFieldErrors();

        const selectedEventId = eventSelect.value;
        const fullName = document.getElementById("fullName").value.trim();
        const email = document.getElementById("email").value.trim();
        const mobile = document.getElementById("mobile").value.trim();
        const organization = document.getElementById("organization").value.trim();

        let hasClientError = false;
        if (!selectedEventId) {
            UI.showAlert("reg-alert", "Please select an event to register.", "error");
            hasClientError = true;
        }
        if (fullName.length < 2) {
            setFieldError("fullName", "Please enter your full name (at least 2 characters).");
            hasClientError = true;
        }
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
            setFieldError("email", "Please enter a valid email address.");
            hasClientError = true;
        }
        if (!/^[0-9]{10,15}$/.test(mobile)) {
            setFieldError("mobile", "Mobile number must be 10 to 15 digits.");
            hasClientError = true;
        }
        if (hasClientError) return;

        submitBtn.disabled = true;
        submitBtn.textContent = "Registering...";

        try {
            const result = await ApiClient.post(`/api/public/events/${encodeURIComponent(selectedEventId)}/registrations`, {
                fullName,
                email,
                mobile,
                organization
            });

            // Cache pass temporarily in sessionStorage for immediate viewing & download
            sessionStorage.setItem(`eventms_pass_${result.registrationCode}`, JSON.stringify(result));
            sessionStorage.setItem("eventms_last_pass", JSON.stringify(result));
            window.location.href = `/registration-success.html?code=${encodeURIComponent(result.registrationCode)}`;
        } catch (err) {
            if (err.data && err.data.fieldErrors) {
                Object.entries(err.data.fieldErrors).forEach(([field, msg]) => setFieldError(field, msg));
            }
            UI.showAlert("reg-alert", err.message || "Registration failed.", "error");
            submitBtn.disabled = false;
            submitBtn.textContent = "Confirm Registration & Generate QR Pass";
        }
    });
}

function clearFieldErrors() {
    document.querySelectorAll(".field-error").forEach(el => { el.textContent = ""; });
}

function setFieldError(field, msg) {
    const el = document.querySelector(`.field-error[data-error-for="${field}"]`);
    if (el) el.textContent = msg;
}

function initRegistrationSuccessPage() {
    const code = UI.getQueryParam("code");
    let passData = null;

    if (code) {
        const raw = sessionStorage.getItem(`eventms_pass_${code}`);
        if (raw) passData = JSON.parse(raw);
    }
    if (!passData) {
        const fallback = sessionStorage.getItem("eventms_last_pass");
        if (fallback) passData = JSON.parse(fallback);
    }

    if (!passData) {
        document.getElementById("pass-card").classList.add("hidden");
        UI.showAlert(
            "success-alert",
            code
                ? `Pass session expired. Open "My Ticket" with code ${code} to verify your email/mobile and regenerate your QR pass.`
                : "No registration data found. Please register or open My Ticket.",
            "info"
        );
        return;
    }

    document.getElementById("pass-code").textContent = passData.registrationCode;
    document.getElementById("pass-qr-img").src = passData.qrImageBase64;
    document.getElementById("view-ticket-link").href =
        `/my-ticket.html?code=${encodeURIComponent(passData.registrationCode)}`;

    document.getElementById("pass-details").innerHTML = `
        <div class="detail-item"><div class="label">Participant</div><div class="value">${UI.escapeHtml(passData.participantName)}</div></div>
        <div class="detail-item"><div class="label">Event</div><div class="value">${UI.escapeHtml(passData.eventName)}</div></div>
        <div class="detail-item"><div class="label">Date &amp; Time</div><div class="value">${UI.escapeHtml(UI.formatDate(passData.eventDate))} (${UI.escapeHtml(UI.formatTime(passData.startTime))} - ${UI.escapeHtml(UI.formatTime(passData.endTime))})</div></div>
        <div class="detail-item"><div class="label">Venue</div><div class="value">${UI.escapeHtml(passData.venue)}</div></div>
        <div class="detail-item"><div class="label">Email</div><div class="value">${UI.escapeHtml(passData.email)}</div></div>
        <div class="detail-item"><div class="label">Mobile</div><div class="value">${UI.escapeHtml(passData.mobile)}</div></div>
    `;

    document.getElementById("download-png-btn").addEventListener("click", () => {
        const a = document.createElement("a");
        a.href = passData.qrImageBase64;
        a.download = `qr-pass-${passData.registrationCode}.png`;
        a.click();
    });

    document.getElementById("download-pdf-btn").addEventListener("click", async () => {
        try {
            await ApiClient.downloadFile(
                `/api/public/registrations/${encodeURIComponent(passData.registrationCode)}/pass-pdf`,
                {
                    method: "POST",
                    body: JSON.stringify({ qrToken: passData.qrToken })
                },
                `qr-pass-${passData.registrationCode}.pdf`
            );
        } catch (err) {
            UI.showAlert("success-alert", err.message || "Failed to download PDF pass.", "error");
        }
    });
}

