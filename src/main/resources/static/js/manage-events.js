/**
 * Organizer event listing and registration status toggling (manage-events.html).
 */
document.addEventListener("DOMContentLoaded", async () => {
    const user = await UI.initOrganizerHeader();
    if (!user) return;

    await loadOrganizerEvents();
});

async function loadOrganizerEvents() {
    const tbody = document.getElementById("manage-events-body");
    try {
        const events = await ApiClient.get("/api/events");
        if (events.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="empty-state">No events found. <a href="/create-event.html">Create an event</a>.</td></tr>`;
            return;
        }

        tbody.innerHTML = events.map(evt => {
            const isClosed = evt.registrationStatus === "CLOSED";
            const isFull = evt.registrationStatus === "FULL";
            const toggleLabel = isClosed ? "Reopen" : "Close";
            const nextStatus = isClosed ? "OPEN" : "CLOSED";
            const toggleDisabled = isFull && evt.availableSeats === 0 ? "disabled" : "";

            return `
                <tr>
                    <td><strong>${UI.escapeHtml(evt.eventName)}</strong></td>
                    <td>${UI.escapeHtml(UI.formatDate(evt.eventDate))}<br><small style="color:var(--muted);">${UI.escapeHtml(UI.formatTime(evt.startTime))} - ${UI.escapeHtml(UI.formatTime(evt.endTime))}</small></td>
                    <td>${UI.escapeHtml(evt.venue)}</td>
                    <td>${evt.registeredCount} / ${evt.capacity}</td>
                    <td>${evt.availableSeats}</td>
                    <td>${UI.statusBadge(evt.registrationStatus)}</td>
                    <td>
                        <div class="table-actions">
                            <a href="/create-event.html?id=${evt.id}" class="btn btn-outline btn-sm">Edit</a>
                            <button type="button" class="btn btn-outline btn-sm" ${toggleDisabled}
                                    onclick="toggleEventStatus(${evt.id}, '${nextStatus}')">${toggleLabel}</button>
                            <a href="/participants.html?eventId=${evt.id}" class="btn btn-outline btn-sm">Participants</a>
                            <a href="/qr-scanner.html?eventId=${evt.id}" class="btn btn-primary btn-sm">Scan</a>
                        </div>
                    </td>
                </tr>
            `;
        }).join("");
    } catch (err) {
        UI.showAlert("manage-events-alert", err.message || "Failed to load events.", "error");
        tbody.innerHTML = "";
    }
}

async function toggleEventStatus(eventId, newStatus) {
    UI.hideAlert("manage-events-alert");
    try {
        await ApiClient.patch(`/api/events/${eventId}/status`, { registrationStatus: newStatus });
        UI.showAlert("manage-events-alert", `Event status updated to ${newStatus}.`, "success");
        await loadOrganizerEvents();
    } catch (err) {
        UI.showAlert("manage-events-alert", err.message || "Could not update status.", "error");
    }
}

