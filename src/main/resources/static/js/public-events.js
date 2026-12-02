/**
 * Handles public event browsing on index.html, events.html, and event-details.html.
 */
document.addEventListener("DOMContentLoaded", () => {
    if (document.getElementById("home-events-grid")) {
        loadHomeEvents();
    }
    if (document.getElementById("events-grid")) {
        initEventsCatalog();
    }
    if (document.getElementById("event-details-card")) {
        loadEventDetails();
    }
});

function buildEventCardHtml(evt) {
    const canRegister = evt.registrationStatus === "OPEN" && evt.availableSeats > 0;
    const registerBtn = canRegister
        ? `<a href="/registration.html?eventId=${evt.id}" class="btn btn-primary btn-sm">Register Now</a>`
        : `<button type="button" class="btn btn-outline btn-sm" disabled>${UI.escapeHtml(evt.registrationStatus)}</button>`;

    return `
        <article class="event-card">
            <div>
                <div class="event-card-top">
                    <h3>${UI.escapeHtml(evt.eventName)}</h3>
                    ${UI.statusBadge(evt.registrationStatus)}
                </div>
                <p class="event-desc" style="margin-top:0.5rem;">${UI.escapeHtml(evt.description)}</p>
            </div>
            <div>
                <div class="event-meta">
                    <div><span>Date:</span> ${UI.escapeHtml(UI.formatDate(evt.eventDate))}</div>
                    <div><span>Time:</span> ${UI.escapeHtml(UI.formatTime(evt.startTime))} - ${UI.escapeHtml(UI.formatTime(evt.endTime))}</div>
                    <div><span>Venue:</span> ${UI.escapeHtml(evt.venue)}</div>
                    <div><span>Available Seats:</span> <strong>${evt.availableSeats}</strong> / ${evt.capacity}</div>
                </div>
                <div class="event-card-actions" style="margin-top:0.9rem;">
                    <a href="/event-details.html?id=${evt.id}" class="btn btn-outline btn-sm">View Details</a>
                    ${registerBtn}
                </div>
            </div>
        </article>
    `;
}

async function loadHomeEvents() {
    const grid = document.getElementById("home-events-grid");
    try {
        const events = await ApiClient.get("/api/public/events");
        const featured = events.slice(0, 6);
        if (featured.length === 0) {
            grid.innerHTML = `<div class="card empty-state">No events are currently scheduled. Check back soon!</div>`;
            return;
        }
        grid.innerHTML = featured.map(buildEventCardHtml).join("");
    } catch (err) {
        UI.showAlert("home-alert", err.message || "Failed to load events.", "error");
        grid.innerHTML = "";
    }
}

async function initEventsCatalog() {
    const grid = document.getElementById("events-grid");
    const searchInput = document.getElementById("event-search");
    const statusSelect = document.getElementById("event-status-filter");
    let allEvents = [];

    const renderFiltered = () => {
        const q = (searchInput.value || "").trim().toLowerCase();
        const status = statusSelect.value;

        const filtered = allEvents.filter(evt => {
            const matchesStatus = status === "ALL" || evt.registrationStatus === status;
            const matchesText = !q
                || evt.eventName.toLowerCase().includes(q)
                || evt.venue.toLowerCase().includes(q)
                || evt.description.toLowerCase().includes(q);
            return matchesStatus && matchesText;
        });

        if (filtered.length === 0) {
            grid.innerHTML = `<div class="card empty-state">No events match your search criteria.</div>`;
            return;
        }
        grid.innerHTML = filtered.map(buildEventCardHtml).join("");
    };

    try {
        allEvents = await ApiClient.get("/api/public/events");
        renderFiltered();
        searchInput.addEventListener("input", renderFiltered);
        statusSelect.addEventListener("change", renderFiltered);
    } catch (err) {
        UI.showAlert("events-alert", err.message || "Failed to load events.", "error");
        grid.innerHTML = "";
    }
}

async function loadEventDetails() {
    const card = document.getElementById("event-details-card");
    const eventId = UI.getQueryParam("id");
    if (!eventId) {
        card.innerHTML = `<div class="empty-state">No event selected. <a href="/events.html">Browse events</a>.</div>`;
        return;
    }

    try {
        const evt = await ApiClient.get(`/api/public/events/${encodeURIComponent(eventId)}`);
        const canRegister = evt.registrationStatus === "OPEN" && evt.availableSeats > 0;

        card.innerHTML = `
            <div class="section-header" style="margin-bottom:0.75rem;">
                <div>
                    <h1>${UI.escapeHtml(evt.eventName)}</h1>
                </div>
                ${UI.statusBadge(evt.registrationStatus)}
            </div>
            <p style="margin-bottom:1.25rem; white-space:pre-line;">${UI.escapeHtml(evt.description)}</p>

            <div class="detail-list">
                <div class="detail-item">
                    <div class="label">Event Date</div>
                    <div class="value">${UI.escapeHtml(UI.formatDate(evt.eventDate))}</div>
                </div>
                <div class="detail-item">
                    <div class="label">Schedule</div>
                    <div class="value">${UI.escapeHtml(UI.formatTime(evt.startTime))} - ${UI.escapeHtml(UI.formatTime(evt.endTime))}</div>
                </div>
                <div class="detail-item">
                    <div class="label">Venue</div>
                    <div class="value">${UI.escapeHtml(evt.venue)}</div>
                </div>
                <div class="detail-item">
                    <div class="label">Seat Availability</div>
                    <div class="value">${evt.availableSeats} available of ${evt.capacity} (${evt.registeredCount} registered)</div>
                </div>
            </div>

            <div class="hero-actions" style="margin-top:1.25rem;">
                ${canRegister
                    ? `<a href="/registration.html?eventId=${evt.id}" class="btn btn-primary">Register for This Event</a>`
                    : `<button type="button" class="btn btn-outline" disabled>Registration ${UI.escapeHtml(evt.registrationStatus)}</button>`}
                <a href="/events.html" class="btn btn-outline">Browse Other Events</a>
            </div>
        `;
    } catch (err) {
        UI.showAlert("details-alert", err.message || "Event not found.", "error");
        card.innerHTML = "";
    }
}

