/**
 * Participant search, filtering, details modal, and inline manual check-in (participants.html).
 */
document.addEventListener("DOMContentLoaded", async () => {
    const user = await UI.initOrganizerHeader();
    if (!user) return;

    const eventSelect = document.getElementById("participant-event-select");
    const searchInput = document.getElementById("participant-search");
    const statusFilter = document.getElementById("participant-status-filter");
    const refreshBtn = document.getElementById("participant-refresh-btn");
    const tbody = document.getElementById("participants-body");
    const modal = document.getElementById("participant-modal");
    const preselectedEventId = UI.getQueryParam("eventId");

    document.getElementById("close-modal-btn").addEventListener("click", () => {
        modal.classList.add("hidden");
    });

    try {
        const events = await ApiClient.get("/api/events");
        if (events.length === 0) {
            eventSelect.innerHTML = `<option value="">No events available</option>`;
            tbody.innerHTML = `<tr><td colspan="8" class="empty-state">Create an event first to view participants.</td></tr>`;
            return;
        }

        eventSelect.innerHTML = events.map(e =>
            `<option value="${e.id}">${UI.escapeHtml(e.eventName)} (${UI.escapeHtml(UI.formatDate(e.eventDate))})</option>`
        ).join("");

        if (preselectedEventId && events.some(e => String(e.id) === String(preselectedEventId))) {
            eventSelect.value = String(preselectedEventId);
        }

        await loadParticipants();
    } catch (err) {
        UI.showAlert("participants-alert", err.message || "Failed to load events.", "error");
    }

    async function loadParticipants() {
        const eventId = eventSelect.value;
        if (!eventId) return;

        UI.hideAlert("participants-alert");
        const params = new URLSearchParams();
        if (searchInput.value.trim()) params.set("search", searchInput.value.trim());
        if (statusFilter.value) params.set("status", statusFilter.value);

        try {
            const list = await ApiClient.get(`/api/events/${eventId}/registrations?${params.toString()}`);
            if (list.length === 0) {
                tbody.innerHTML = `<tr><td colspan="8" class="empty-state">No matching participants found.</td></tr>`;
                return;
            }

            tbody.innerHTML = list.map(p => `
                <tr>
                    <td><span class="reg-code" style="font-size:0.86rem;">${UI.escapeHtml(p.registrationCode)}</span></td>
                    <td><strong>${UI.escapeHtml(p.participantName)}</strong></td>
                    <td>${UI.escapeHtml(p.email)}</td>
                    <td>${UI.escapeHtml(p.mobile)}</td>
                    <td>${UI.escapeHtml(UI.formatDateTime(p.registrationTime))}</td>
                    <td>${UI.statusBadge(p.attendanceStatus)}</td>
                    <td>${UI.escapeHtml(UI.formatDateTime(p.checkInTime))}</td>
                    <td>
                        <div class="table-actions">
                            <button type="button" class="btn btn-outline btn-sm" onclick="viewParticipantDetails(${p.registrationId})">Details</button>
                            ${p.attendanceStatus !== "PRESENT"
                                ? `<button type="button" class="btn btn-success btn-sm" onclick="quickManualCheckIn(${p.eventId}, '${UI.escapeHtml(p.registrationCode)}')">Check In</button>`
                                : ""}
                        </div>
                    </td>
                </tr>
            `).join("");
        } catch (err) {
            UI.showAlert("participants-alert", err.message || "Failed to load participants.", "error");
        }
    }

    eventSelect.addEventListener("change", loadParticipants);
    statusFilter.addEventListener("change", loadParticipants);
    refreshBtn.addEventListener("click", loadParticipants);
    searchInput.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
            e.preventDefault();
            loadParticipants();
        }
    });

    window.reloadParticipantsList = loadParticipants;
});

async function viewParticipantDetails(registrationId) {
    try {
        const p = await ApiClient.get(`/api/registrations/${registrationId}`);
        document.getElementById("modal-details-content").innerHTML = `
            <div class="detail-item"><div class="label">Registration Code</div><div class="value">${UI.escapeHtml(p.registrationCode)}</div></div>
            <div class="detail-item"><div class="label">Full Name</div><div class="value">${UI.escapeHtml(p.participantName)}</div></div>
            <div class="detail-item"><div class="label">Email</div><div class="value">${UI.escapeHtml(p.email)}</div></div>
            <div class="detail-item"><div class="label">Mobile</div><div class="value">${UI.escapeHtml(p.mobile)}</div></div>
            <div class="detail-item"><div class="label">Organization</div><div class="value">${UI.escapeHtml(p.organization || "-")}</div></div>
            <div class="detail-item"><div class="label">Event</div><div class="value">${UI.escapeHtml(p.eventName)}</div></div>
            <div class="detail-item"><div class="label">Registration Time</div><div class="value">${UI.escapeHtml(UI.formatDateTime(p.registrationTime))}</div></div>
            <div class="detail-item"><div class="label">Attendance Status</div><div class="value">${UI.escapeHtml(p.attendanceStatus.replace(/_/g, " "))}</div></div>
            <div class="detail-item"><div class="label">Check-In Time</div><div class="value">${UI.escapeHtml(UI.formatDateTime(p.checkInTime))}</div></div>
            <div class="detail-item"><div class="label">Checked In By</div><div class="value">${UI.escapeHtml(p.checkedInByName || "-")}</div></div>
        `;
        document.getElementById("participant-modal").classList.remove("hidden");
    } catch (err) {
        UI.showAlert("participants-alert", err.message || "Could not load participant details.", "error");
    }
}

async function quickManualCheckIn(eventId, registrationCode) {
    UI.hideAlert("participants-alert");
    try {
        const res = await ApiClient.post("/api/attendance/manual", {
            eventId,
            identifier: registrationCode
        });
        UI.showAlert("participants-alert", res.message || "Checked in successfully.", "success");
        if (window.reloadParticipantsList) {
            await window.reloadParticipantsList();
        }
    } catch (err) {
        UI.showAlert("participants-alert", err.message || "Check-in failed.", "error");
    }
}

