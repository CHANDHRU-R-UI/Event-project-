/**
 * Admin-only Organizer CRUD management page (admin-organizers.html).
 */
document.addEventListener("DOMContentLoaded", async () => {
    const user = await UI.initOrganizerHeader();
    if (!user) return;

    if (user.role !== "ROLE_ADMIN") {
        window.location.href = "/dashboard.html";
        return;
    }

    const searchInput = document.getElementById("org-search-input");
    const searchBtn = document.getElementById("org-search-btn");
    const tbody = document.getElementById("organizers-body");
    const modal = document.getElementById("organizer-modal");
    const form = document.getElementById("organizer-crud-form");
    const saveBtn = document.getElementById("org-save-btn");

    const openModal = (organizer = null) => {
        UI.hideAlert("org-modal-alert");
        document.querySelectorAll(".field-error").forEach(el => { el.textContent = ""; });
        form.reset();

        const editIdInput = document.getElementById("org-edit-id");
        const passwordInput = document.getElementById("org-password");
        const passwordLabel = document.getElementById("org-password-label");
        const enabledGroup = document.getElementById("org-enabled-group");

        if (organizer) {
            editIdInput.value = organizer.id;
            document.getElementById("org-modal-title").textContent = "Edit Organizer";
            document.getElementById("org-name").value = organizer.name;
            document.getElementById("org-organization").value = organizer.organization || "";
            document.getElementById("org-management-id").value = organizer.managementId || "";
            document.getElementById("org-email").value = organizer.email;
            document.getElementById("org-enabled").checked = organizer.enabled;
            passwordLabel.textContent = "New Password (leave blank to keep current)";
            passwordInput.required = false;
            passwordInput.placeholder = "Optional (min. 8 characters)";
            enabledGroup.classList.remove("hidden");
        } else {
            editIdInput.value = "";
            document.getElementById("org-modal-title").textContent = "Add Organizer";
            document.getElementById("org-enabled").checked = true;
            passwordLabel.textContent = "Password *";
            passwordInput.required = true;
            passwordInput.placeholder = "Minimum 8 characters";
            enabledGroup.classList.add("hidden");
        }

        modal.classList.remove("hidden");
    };

    const closeModal = () => modal.classList.add("hidden");

    document.getElementById("open-create-modal-btn").addEventListener("click", () => openModal(null));
    document.getElementById("close-org-modal-btn").addEventListener("click", closeModal);
    document.getElementById("cancel-org-modal-btn").addEventListener("click", closeModal);

    async function loadOrganizers() {
        UI.hideAlert("admin-org-alert");
        const params = new URLSearchParams();
        if (searchInput.value.trim()) {
            params.set("search", searchInput.value.trim());
        }

        try {
            const list = await ApiClient.get(`/api/admin/organizers?${params.toString()}`);
            if (list.length === 0) {
                tbody.innerHTML = `<tr><td colspan="7" class="empty-state">No organizer accounts found.</td></tr>`;
                return;
            }

            tbody.innerHTML = list.map(org => {
                const statusBadge = org.enabled
                    ? `<span class="badge badge-success">ACTIVE</span>`
                    : `<span class="badge badge-error">DISABLED</span>`;
                const toggleLabel = org.enabled ? "Disable" : "Enable";
                const nextEnabled = !org.enabled;

                return `
                    <tr>
                        <td><strong>${UI.escapeHtml(org.name)}</strong></td>
                        <td>${UI.escapeHtml(org.email)}</td>
                        <td>${UI.escapeHtml(org.organization || "-")}</td>
                        <td>${UI.escapeHtml(org.managementId || "-")}</td>
                        <td>${org.eventCount}</td>
                        <td>${statusBadge}</td>
                        <td>
                            <div class="table-actions">
                                <button type="button" class="btn btn-outline btn-sm" onclick="editOrganizer(${org.id})">Edit</button>
                                <button type="button" class="btn btn-outline btn-sm" onclick="toggleOrganizerStatus(${org.id}, ${nextEnabled})">${toggleLabel}</button>
                                <button type="button" class="btn btn-danger btn-sm" onclick="deleteOrganizer(${org.id}, '${UI.escapeHtml(org.name)}')">Delete</button>
                            </div>
                        </td>
                    </tr>
                `;
            }).join("");
        } catch (err) {
            UI.showAlert("admin-org-alert", err.message || "Failed to load organizers.", "error");
        }
    }

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        UI.hideAlert("org-modal-alert");
        document.querySelectorAll(".field-error").forEach(el => { el.textContent = ""; });

        const editId = document.getElementById("org-edit-id").value;
        const name = document.getElementById("org-name").value.trim();
        const organization = document.getElementById("org-organization").value.trim();
        const managementId = document.getElementById("org-management-id").value.trim();
        const email = document.getElementById("org-email").value.trim();
        const password = document.getElementById("org-password").value;
        const enabled = document.getElementById("org-enabled").checked;

        saveBtn.disabled = true;
        saveBtn.textContent = "Saving...";

        try {
            if (editId) {
                await ApiClient.put(`/api/admin/organizers/${editId}`, {
                    name,
                    organization,
                    managementId,
                    email,
                    newPassword: password || null,
                    enabled
                });
                UI.showAlert("admin-org-alert", "Organizer updated successfully.", "success");
            } else {
                await ApiClient.post("/api/admin/organizers", {
                    name,
                    organization,
                    managementId,
                    email,
                    password
                });
                UI.showAlert("admin-org-alert", "Organizer created successfully.", "success");
            }
            closeModal();
            await loadOrganizers();
        } catch (err) {
            if (err.data && err.data.fieldErrors) {
                Object.entries(err.data.fieldErrors).forEach(([field, msg]) => {
                    const el = document.querySelector(`.field-error[data-error-for="${field}"]`);
                    if (el) el.textContent = msg;
                });
            }
            UI.showAlert("org-modal-alert", err.message || "Failed to save organizer.", "error");
        } finally {
            saveBtn.disabled = false;
            saveBtn.textContent = "Save Organizer";
        }
    });

    searchBtn.addEventListener("click", loadOrganizers);
    searchInput.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
            e.preventDefault();
            loadOrganizers();
        }
    });

    window.editOrganizer = async (id) => {
        try {
            const org = await ApiClient.get(`/api/admin/organizers/${id}`);
            openModal(org);
        } catch (err) {
            UI.showAlert("admin-org-alert", err.message || "Could not load organizer.", "error");
        }
    };

    window.toggleOrganizerStatus = async (id, enabled) => {
        UI.hideAlert("admin-org-alert");
        try {
            await ApiClient.patch(`/api/admin/organizers/${id}/status`, { enabled });
            UI.showAlert(
                "admin-org-alert",
                `Organizer ${enabled ? "enabled" : "disabled"} successfully.`,
                "success"
            );
            await loadOrganizers();
        } catch (err) {
            UI.showAlert("admin-org-alert", err.message || "Could not update organizer status.", "error");
        }
    };

    window.deleteOrganizer = async (id, name) => {
        if (!window.confirm(`Delete organizer "${name}"? This cannot be undone.`)) {
            return;
        }
        UI.hideAlert("admin-org-alert");
        try {
            await ApiClient.del(`/api/admin/organizers/${id}`);
            UI.showAlert("admin-org-alert", `Organizer "${name}" deleted.`, "success");
            await loadOrganizers();
        } catch (err) {
            UI.showAlert("admin-org-alert", err.message || "Could not delete organizer.", "error");
        }
    };

    await loadOrganizers();
});
