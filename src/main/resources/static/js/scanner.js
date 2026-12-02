/**
 * Camera QR code scanning (via html5-qrcode) and manual check-in fallback (qr-scanner.html).
 */
document.addEventListener("DOMContentLoaded", async () => {
    const user = await UI.initOrganizerHeader();
    if (!user) return;

    const eventSelect = document.getElementById("scanner-event-select");
    const liveStatsBadge = document.getElementById("scanner-live-stats");
    const startBtn = document.getElementById("start-camera-btn");
    const stopBtn = document.getElementById("stop-camera-btn");
    const manualForm = document.getElementById("manual-checkin-form");
    const preselectedEventId = UI.getQueryParam("eventId");

    let html5QrCode = null;
    let isScanningActive = false;
    let isProcessingScan = false;
    let lastToken = "";
    let lastScanTime = 0;

    try {
        const events = await ApiClient.get("/api/events");
        if (events.length === 0) {
            eventSelect.innerHTML = `<option value="">No events available</option>`;
            startBtn.disabled = true;
            document.getElementById("manual-checkin-btn").disabled = true;
            return;
        }

        eventSelect.innerHTML = events.map(e =>
            `<option value="${e.id}">${UI.escapeHtml(e.eventName)} (${UI.escapeHtml(UI.formatDate(e.eventDate))})</option>`
        ).join("");

        if (preselectedEventId && events.some(e => String(e.id) === String(preselectedEventId))) {
            eventSelect.value = String(preselectedEventId);
        }

        await refreshLiveStats();
    } catch (err) {
        UI.showAlert("scan-result-alert", err.message || "Failed to load events.", "error");
    }

    eventSelect.addEventListener("change", refreshLiveStats);

    startBtn.addEventListener("click", async () => {
        if (isScanningActive) return;
        UI.hideAlert("scan-result-alert");

        if (typeof Html5Qrcode === "undefined") {
            UI.showAlert("scan-result-alert", "QR scanner library failed to load.", "error");
            return;
        }

        try {
            html5QrCode = new Html5Qrcode("qr-reader");
            await html5QrCode.start(
                { facingMode: "environment" },
                { fps: 10, qrbox: { width: 230, height: 230 } },
                onQrDecoded,
                () => { /* ignore per-frame miss */ }
            );
            isScanningActive = true;
            startBtn.disabled = true;
            stopBtn.disabled = false;
        } catch (err) {
            UI.showAlert(
                "scan-result-alert",
                "Camera access denied or unavailable. Please grant permission or use Manual Check-In.",
                "warning"
            );
        }
    });

    stopBtn.addEventListener("click", async () => {
        if (!html5QrCode || !isScanningActive) return;
        try {
            await html5QrCode.stop();
            await html5QrCode.clear();
        } catch (ignored) {
            // ignore stop errors
        } finally {
            isScanningActive = false;
            startBtn.disabled = false;
            stopBtn.disabled = true;
            document.getElementById("qr-reader").innerHTML = "<span>Camera preview is stopped</span>";
        }
    });

    manualForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const eventId = Number(eventSelect.value);
        const identifier = document.getElementById("manual-identifier").value.trim();
        if (!eventId || !identifier) return;

        UI.hideAlert("scan-result-alert");
        try {
            const res = await ApiClient.post("/api/attendance/manual", { eventId, identifier });
            UI.showAlert("scan-result-alert", res.message, "success");
            renderLastCheckIn(res);
            document.getElementById("manual-identifier").value = "";
            await refreshLiveStats();
        } catch (err) {
            UI.showAlert("scan-result-alert", err.message || "Manual check-in failed.", "error");
        }
    });

    async function onQrDecoded(decodedText) {
        const now = Date.now();
        // Prevent duplicate frames of the same QR code within 3 seconds
        if (isProcessingScan || (decodedText === lastToken && now - lastScanTime < 3000)) {
            return;
        }

        isProcessingScan = true;
        lastToken = decodedText;
        lastScanTime = now;

        const eventId = Number(eventSelect.value);
        try {
            const res = await ApiClient.post("/api/attendance/scan", {
                qrToken: decodedText,
                eventId
            });
            UI.showAlert("scan-result-alert", res.message, "success");
            renderLastCheckIn(res);
            await refreshLiveStats();
        } catch (err) {
            UI.showAlert("scan-result-alert", err.message || "QR verification failed.", "error");
        } finally {
            setTimeout(() => { isProcessingScan = false; }, 1200);
        }
    }

    async function refreshLiveStats() {
        const eventId = eventSelect.value;
        if (!eventId) return;
        try {
            const summary = await ApiClient.get(`/api/events/${eventId}/attendance/summary`);
            liveStatsBadge.textContent =
                `Present: ${summary.presentCount} / ${summary.totalRegistered} (${summary.attendancePercentage}%)`;
        } catch (ignored) {
            liveStatsBadge.textContent = "Present: - / -";
        }
    }

    function renderLastCheckIn(res) {
        document.getElementById("last-checkin-card").classList.remove("hidden");
        document.getElementById("last-checkin-details").innerHTML = `
            <div class="detail-item"><div class="label">Participant</div><div class="value">${UI.escapeHtml(res.participantName)}</div></div>
            <div class="detail-item"><div class="label">Registration Code</div><div class="value">${UI.escapeHtml(res.registrationCode)}</div></div>
            <div class="detail-item"><div class="label">Event</div><div class="value">${UI.escapeHtml(res.eventName)}</div></div>
            <div class="detail-item"><div class="label">Check-In Time</div><div class="value">${UI.escapeHtml(UI.formatDateTime(res.checkInTime))}</div></div>
        `;
    }
});

