/**
 * Event-wise attendance summary, CSV export, and feedback report (attendance-reports.html).
 */
document.addEventListener("DOMContentLoaded", async () => {
    const user = await UI.initOrganizerHeader();
    if (!user) return;

    const eventSelect = document.getElementById("report-event-select");
    const exportBtn = document.getElementById("export-csv-btn");
    const preselectedEventId = UI.getQueryParam("eventId");

    try {
        const events = await ApiClient.get("/api/events");
        if (events.length === 0) {
            eventSelect.innerHTML = `<option value="">No events available</option>`;
            return;
        }

        eventSelect.innerHTML = events.map(e =>
            `<option value="${e.id}">${UI.escapeHtml(e.eventName)} (${UI.escapeHtml(UI.formatDate(e.eventDate))})</option>`
        ).join("");

        if (preselectedEventId && events.some(e => String(e.id) === String(preselectedEventId))) {
            eventSelect.value = String(preselectedEventId);
        }

        exportBtn.disabled = false;
        await loadEventReport(eventSelect.value);
    } catch (err) {
        UI.showAlert("reports-alert", err.message || "Failed to load events.", "error");
    }

    eventSelect.addEventListener("change", () => {
        if (eventSelect.value) {
            loadEventReport(eventSelect.value);
        }
    });

    exportBtn.addEventListener("click", async () => {
        const eventId = eventSelect.value;
        if (!eventId) return;
        try {
            await ApiClient.downloadFile(
                `/api/events/${eventId}/attendance/export`,
                { method: "GET" },
                `attendance-event-${eventId}.csv`
            );
        } catch (err) {
            UI.showAlert("reports-alert", err.message || "CSV export failed.", "error");
        }
    });

    async function loadEventReport(eventId) {
        UI.hideAlert("reports-alert");
        try {
            const [summary, attendanceList, feedbackSummary] = await Promise.all([
                ApiClient.get(`/api/events/${eventId}/attendance/summary`),
                ApiClient.get(`/api/events/${eventId}/attendance`),
                ApiClient.get(`/api/events/${eventId}/feedback`)
            ]);

            document.getElementById("rep-capacity").textContent = summary.capacity;
            document.getElementById("rep-registered").textContent = summary.totalRegistered;
            document.getElementById("rep-present").textContent = summary.presentCount;
            document.getElementById("rep-absent").textContent = summary.absentCount;
            document.getElementById("rep-pct").textContent = `${summary.attendancePercentage}%`;

            const attBody = document.getElementById("report-attendance-body");
            if (attendanceList.length === 0) {
                attBody.innerHTML = `<tr><td colspan="7" class="empty-state">No participants have checked in yet.</td></tr>`;
            } else {
                attBody.innerHTML = attendanceList.map(a => `
                    <tr>
                        <td><span class="reg-code" style="font-size:0.86rem;">${UI.escapeHtml(a.registrationCode)}</span></td>
                        <td><strong>${UI.escapeHtml(a.participantName)}</strong></td>
                        <td>${UI.escapeHtml(a.email)}</td>
                        <td>${UI.escapeHtml(a.mobile)}</td>
                        <td>${UI.statusBadge(a.attendanceStatus)}</td>
                        <td>${UI.escapeHtml(UI.formatDateTime(a.checkInTime))}</td>
                        <td>${UI.escapeHtml(a.checkedInByName || "-")}</td>
                    </tr>
                `).join("");
            }

            const fbBadge = document.getElementById("feedback-summary-badge");
            fbBadge.textContent = feedbackSummary.totalResponses > 0
                ? `${feedbackSummary.averageRating} / 5 (${feedbackSummary.totalResponses} responses)`
                : "No ratings yet";

            const fbBody = document.getElementById("report-feedback-body");
            if (!feedbackSummary.feedbackList || feedbackSummary.feedbackList.length === 0) {
                fbBody.innerHTML = `<tr><td colspan="5" class="empty-state">No feedback submitted for this event yet.</td></tr>`;
            } else {
                fbBody.innerHTML = feedbackSummary.feedbackList.map(fb => `
                    <tr>
                        <td><strong>${UI.escapeHtml(fb.participantName)}</strong></td>
                        <td>${UI.escapeHtml(fb.registrationCode)}</td>
                        <td><span class="badge badge-success">${fb.rating} / 5</span></td>
                        <td>${UI.escapeHtml(fb.comments || "-")}</td>
                        <td>${UI.escapeHtml(UI.formatDateTime(fb.submittedAt))}</td>
                    </tr>
                `).join("");
            }
        } catch (err) {
            UI.showAlert("reports-alert", err.message || "Failed to load report.", "error");
        }
    }
});

