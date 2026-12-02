/**
 * Organizer create and edit event form (create-event.html).
 */
document.addEventListener("DOMContentLoaded", async () => {
    const user = await UI.initOrganizerHeader();
    if (!user) return;

    const editEventId = UI.getQueryParam("id");
    const form = document.getElementById("event-form");
    const submitBtn = document.getElementById("event-submit-btn");

    if (editEventId) {
        document.getElementById("event-form-title").textContent = "Edit Event";
        document.getElementById("event-form-subtitle").textContent = "Update event details or adjust capacity.";
        submitBtn.textContent = "Update Event";

        try {
            const evt = await ApiClient.get(`/api/events/${encodeURIComponent(editEventId)}`);
            document.getElementById("eventName").value = evt.eventName;
            document.getElementById("description").value = evt.description;
            document.getElementById("eventDate").value = evt.eventDate;
            document.getElementById("startTime").value = UI.formatTime(evt.startTime);
            document.getElementById("endTime").value = UI.formatTime(evt.endTime);
            document.getElementById("venue").value = evt.venue;
            document.getElementById("capacity").value = evt.capacity;
        } catch (err) {
            UI.showAlert("event-form-alert", err.message || "Failed to load event.", "error");
            submitBtn.disabled = true;
        }
    }

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        UI.hideAlert("event-form-alert");
        document.querySelectorAll(".field-error").forEach(el => { el.textContent = ""; });

        const payload = {
            eventName: document.getElementById("eventName").value.trim(),
            description: document.getElementById("description").value.trim(),
            eventDate: document.getElementById("eventDate").value,
            startTime: document.getElementById("startTime").value,
            endTime: document.getElementById("endTime").value,
            venue: document.getElementById("venue").value.trim(),
            capacity: Number(document.getElementById("capacity").value)
        };

        submitBtn.disabled = true;
        submitBtn.textContent = editEventId ? "Updating..." : "Saving...";

        try {
            if (editEventId) {
                await ApiClient.put(`/api/events/${encodeURIComponent(editEventId)}`, payload);
            } else {
                await ApiClient.post("/api/events", payload);
            }
            window.location.href = "/manage-events.html";
        } catch (err) {
            if (err.data && err.data.fieldErrors) {
                Object.entries(err.data.fieldErrors).forEach(([field, msg]) => {
                    const el = document.querySelector(`.field-error[data-error-for="${field}"]`);
                    if (el) el.textContent = msg;
                });
            }
            UI.showAlert("event-form-alert", err.message || "Failed to save event.", "error");
            submitBtn.disabled = false;
            submitBtn.textContent = editEventId ? "Update Event" : "Save Event";
        }
    });
});

