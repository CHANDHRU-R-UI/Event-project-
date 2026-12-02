/**
 * Organizer dashboard analytics and periodic refresh (dashboard.html).
 */
document.addEventListener("DOMContentLoaded", async () => {
    const user = await UI.initOrganizerHeader();
    if (!user) return;

    const autoRefreshToggle = document.getElementById("auto-refresh-toggle");
    const refreshBtn = document.getElementById("refresh-dashboard-btn");
    let refreshTimer = null;

    const loadDashboard = async () => {
        try {
            UI.hideAlert("dashboard-alert");
            const data = await ApiClient.get("/api/dashboard/summary");

            document.getElementById("stat-total-events").textContent = data.totalEvents;
            document.getElementById("stat-active-events").textContent = data.activeEvents;
            document.getElementById("stat-total-registrations").textContent = data.totalRegistrations;
            document.getElementById("stat-total-present").textContent = data.totalPresent;
            document.getElementById("stat-total-absent").textContent = data.totalAbsent;
            document.getElementById("stat-attendance-pct").textContent = `${data.overallAttendancePercentage}%`;
            const orgInfo = user.organization
                ? ` | ${user.organization}${user.managementId ? " (" + user.managementId + ")" : ""}`
                : "";
            document.getElementById("last-updated").textContent =
                `Signed in as ${user.email}${orgInfo} | Last updated: ${new Date().toLocaleTimeString()}`;

            const tbody = document.getElementById("dashboard-events-body");
            if (!data.events || data.events.length === 0) {
                tbody.innerHTML = `<tr><td colspan="9" class="empty-state">No events created yet. <a href="/create-event.html">Create your first event</a>.</td></tr>`;
                return;
            }

            tbody.innerHTML = data.events.map(evt => `
                <tr>
                    <td><strong>${UI.escapeHtml(evt.eventName)}</strong><br><small style="color:var(--muted);">${UI.escapeHtml(evt.venue)}</small></td>
                    <td>${UI.escapeHtml(UI.formatDate(evt.eventDate))}</td>
                    <td>${UI.statusBadge(evt.registrationStatus)}</td>
                    <td>${evt.registeredCount} / ${evt.capacity}</td>
                    <td>${evt.availableSeats}</td>
                    <td>${evt.presentCount}</td>
                    <td>${evt.absentCount}</td>
                    <td><strong>${evt.attendancePercentage}%</strong></td>
                    <td>
                        <div class="table-actions">
                            <a href="/participants.html?eventId=${evt.eventId}" class="btn btn-outline btn-sm">Participants</a>
                            <a href="/qr-scanner.html?eventId=${evt.eventId}" class="btn btn-primary btn-sm">Scan</a>
                            <a href="/attendance-reports.html?eventId=${evt.eventId}" class="btn btn-outline btn-sm">Report</a>
                        </div>
                    </td>
                </tr>
            `).join("");
        } catch (err) {
            UI.showAlert("dashboard-alert", err.message || "Failed to load dashboard.", "error");
        }
    };

    const resetTimer = () => {
        if (refreshTimer) clearInterval(refreshTimer);
        if (autoRefreshToggle.checked) {
            refreshTimer = setInterval(loadDashboard, 15000);
        }
    };

    refreshBtn.addEventListener("click", loadDashboard);
    autoRefreshToggle.addEventListener("change", resetTimer);

    await loadDashboard();
    resetTimer();
});

