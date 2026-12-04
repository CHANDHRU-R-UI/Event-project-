/**
 * Common UI formatting, escaping, query-param, and notification helpers.
 */
const UI = {
    escapeHtml(str) {
        if (str === null || str === undefined) return "";
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    },

    getQueryParam(name) {
        return new URLSearchParams(window.location.search).get(name);
    },

    formatDate(dateStr) {
        if (!dateStr) return "-";
        const date = new Date(dateStr + "T00:00:00");
        if (Number.isNaN(date.getTime())) return dateStr;
        return date.toLocaleDateString(undefined, {
            year: "numeric",
            month: "short",
            day: "numeric"
        });
    },

    formatTime(timeStr) {
        if (!timeStr) return "";
        return String(timeStr).substring(0, 5);
    },

    formatDateTime(dtStr) {
        if (!dtStr) return "-";
        const d = new Date(dtStr);
        if (Number.isNaN(d.getTime())) return dtStr;
        return d.toLocaleString(undefined, {
            year: "numeric",
            month: "short",
            day: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
    },

    statusBadge(status) {
        if (status === "OPEN" || status === "PRESENT" || status === "CONFIRMED") {
            return `<span class="badge badge-success">${UI.escapeHtml(status.replace(/_/g, " "))}</span>`;
        }
        if (status === "FULL" || status === "NOT_CHECKED_IN") {
            return `<span class="badge badge-warning">${UI.escapeHtml(status.replace(/_/g, " "))}</span>`;
        }
        if (status === "CLOSED" || status === "CANCELLED") {
            return `<span class="badge badge-error">${UI.escapeHtml(status.replace(/_/g, " "))}</span>`;
        }
        return `<span class="badge badge-neutral">${UI.escapeHtml(status)}</span>`;
    },

    showAlert(containerId, message, type = "error") {
        const el = document.getElementById(containerId);
        if (!el) return;
        el.className = `alert alert-${type}`;
        el.textContent = message;
        el.classList.remove("hidden");
    },

    hideAlert(containerId) {
        const el = document.getElementById(containerId);
        if (!el) return;
        el.classList.add("hidden");
    },

    async initOrganizerHeader() {
        const user = await Auth.requireOrganizer();
        if (!user) return null;

        const badge = document.getElementById("user-badge");
        if (badge) {
            badge.textContent = `${user.name} (${user.role.replace("ROLE_", "")})`;

            // Show Admin-only Organizers CRUD link dynamically in the navbar
            const navLinks = badge.closest(".nav-links");
            if (user.role === "ROLE_ADMIN" && navLinks && !navLinks.querySelector('a[href="/admin-organizers.html"]')) {
                const orgLink = document.createElement("a");
                orgLink.href = "/admin-organizers.html";
                orgLink.textContent = "Organizers";
                if (window.location.pathname === "/admin-organizers.html") {
                    orgLink.classList.add("active");
                }
                navLinks.insertBefore(orgLink, badge);
            }
        }

        const logoutBtn = document.getElementById("logout-btn");
        if (logoutBtn) {
            logoutBtn.addEventListener("click", () => Auth.logout());
        }
        return user;
    }
};

