/**
 * Shared Fetch API helper with automatic CSRF token handling.
 */
const ApiClient = {
    getCookie(name) {
        const cookies = document.cookie ? document.cookie.split("; ") : [];
        for (const cookie of cookies) {
            const idx = cookie.indexOf("=");
            if (idx > -1) {
                const key = cookie.substring(0, idx);
                if (key === name) {
                    return decodeURIComponent(cookie.substring(idx + 1));
                }
            }
        }
        return null;
    },

    async ensureCsrfToken() {
        let token = this.getCookie("XSRF-TOKEN");
        if (!token) {
            await fetch("/api/auth/csrf", { credentials: "same-origin" });
            token = this.getCookie("XSRF-TOKEN");
        }
        return token;
    },

    async request(url, options = {}) {
        const method = (options.method || "GET").toUpperCase();
        const headers = {
            ...(options.headers || {})
        };

        if (options.body && !(options.body instanceof FormData) && !headers["Content-Type"]) {
            headers["Content-Type"] = "application/json";
        }

        if (["POST", "PUT", "PATCH", "DELETE"].includes(method)) {
            const csrfToken = await this.ensureCsrfToken();
            if (csrfToken) {
                headers["X-XSRF-TOKEN"] = csrfToken;
            }
        }

        const response = await fetch(url, {
            ...options,
            method,
            headers,
            credentials: "same-origin"
        });

        const contentType = response.headers.get("content-type") || "";
        const data = contentType.includes("application/json")
            ? await response.json().catch(() => null)
            : await response.text().catch(() => null);

        if (!response.ok) {
            const message = (data && data.message)
                ? data.message
                : `Request failed with status ${response.status}`;
            const error = new Error(message);
            error.status = response.status;
            error.data = data;
            throw error;
        }

        return data;
    },

    get(url) {
        return this.request(url, { method: "GET" });
    },

    post(url, body) {
        return this.request(url, {
            method: "POST",
            body: body ? JSON.stringify(body) : undefined
        });
    },

    put(url, body) {
        return this.request(url, {
            method: "PUT",
            body: body ? JSON.stringify(body) : undefined
        });
    },

    patch(url, body) {
        return this.request(url, {
            method: "PATCH",
            body: body ? JSON.stringify(body) : undefined
        });
    }
};

