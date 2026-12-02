const Auth = {
    async getCurrentUser() {
        try {
            return await ApiClient.get("/api/auth/me");
        } catch (err) {
            if (err.status === 401 || err.status === 403) {
                return null;
            }
            throw err;
        }
    },

    async requireOrganizer() {
        const user = await this.getCurrentUser();
        if (!user) {
            window.location.href = "/login.html";
            return null;
        }
        return user;
    },

    async logout() {
        try {
            await ApiClient.post("/api/auth/logout");
        } finally {
            window.location.href = "/login.html";
        }
    }
};

document.addEventListener("DOMContentLoaded", () => {
    const loginForm = document.getElementById("login-form");
    if (loginForm) {
        initLoginPage(loginForm);
    }
});

async function initLoginPage(form) {
    const existingUser = await Auth.getCurrentUser();
    if (existingUser) {
        window.location.href = "/dashboard.html";
        return;
    }

    const errorBox = document.getElementById("login-error");
    const submitBtn = document.getElementById("login-btn");

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        errorBox.classList.add("hidden");
        submitBtn.disabled = true;
        submitBtn.textContent = "Signing in...";

        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;

        try {
            await ApiClient.post("/api/auth/login", { email, password });
            window.location.href = "/dashboard.html";
        } catch (err) {
            errorBox.textContent = err.message || "Invalid email or password.";
            errorBox.classList.remove("hidden");
            submitBtn.disabled = false;
            submitBtn.textContent = "Sign In";
        }
    });
}

