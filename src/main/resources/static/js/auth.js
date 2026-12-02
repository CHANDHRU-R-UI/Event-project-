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
        initAuthPortal(loginForm);
    }
});

async function initAuthPortal(loginForm) {
    const existingUser = await Auth.getCurrentUser();
    if (existingUser) {
        window.location.href = "/dashboard.html";
        return;
    }

    const alertBox = document.getElementById("login-alert");
    const submitBtn = document.getElementById("login-btn");
    const registerForm = document.getElementById("organizer-register-form");
    const registerBtn = document.getElementById("register-btn");
    const tabSignin = document.getElementById("tab-signin");
    const tabRegister = document.getElementById("tab-register");
    const signinPanel = document.getElementById("signin-panel");
    const registerPanel = document.getElementById("register-panel");

    const showAlert = (message, type = "error") => {
        alertBox.className = `alert alert-${type}`;
        alertBox.textContent = message;
        alertBox.classList.remove("hidden");
    };

    const hideAlert = () => {
        alertBox.classList.add("hidden");
    };

    const switchMode = (mode) => {
        hideAlert();
        if (mode === "register") {
            tabRegister.classList.add("active");
            tabSignin.classList.remove("active");
            registerPanel.classList.remove("hidden");
            signinPanel.classList.add("hidden");
        } else {
            tabSignin.classList.add("active");
            tabRegister.classList.remove("active");
            signinPanel.classList.remove("hidden");
            registerPanel.classList.add("hidden");
        }
    };

    tabSignin.addEventListener("click", () => switchMode("signin"));
    tabRegister.addEventListener("click", () => switchMode("register"));

    const initialMode = new URLSearchParams(window.location.search).get("mode");
    if (initialMode === "register") {
        switchMode("register");
    }

    loginForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        hideAlert();
        submitBtn.disabled = true;
        submitBtn.textContent = "Signing in...";

        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;

        try {
            await ApiClient.post("/api/auth/login", { email, password });
            window.location.href = "/dashboard.html";
        } catch (err) {
            showAlert(err.message || "Invalid email or password.", "error");
            submitBtn.disabled = false;
            submitBtn.textContent = "Sign In";
        }
    });

    if (registerForm) {
        registerForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            hideAlert();
            document.querySelectorAll(".field-error").forEach(el => { el.textContent = ""; });

            const name = document.getElementById("reg-name").value.trim();
            const organization = document.getElementById("reg-organization").value.trim();
            const managementId = document.getElementById("reg-management-id").value.trim();
            const email = document.getElementById("reg-email").value.trim();
            const password = document.getElementById("reg-password").value;
            const confirmPassword = document.getElementById("reg-confirm-password").value;

            if (password !== confirmPassword) {
                showAlert("Passwords do not match.", "error");
                return;
            }

            registerBtn.disabled = true;
            registerBtn.textContent = "Creating Account...";

            try {
                const created = await ApiClient.post("/api/auth/register", {
                    name,
                    organization,
                    managementId,
                    email,
                    password
                });

                registerForm.reset();
                switchMode("signin");
                document.getElementById("email").value = created.email;
                document.getElementById("password").focus();
                showAlert(
                    `Organizer account created for ${created.organization}! Sign in below with your chosen email and password.`,
                    "success"
                );
            } catch (err) {
                if (err.data && err.data.fieldErrors) {
                    Object.entries(err.data.fieldErrors).forEach(([field, msg]) => {
                        const el = document.querySelector(`.field-error[data-error-for="${field}"]`);
                        if (el) el.textContent = msg;
                    });
                }
                showAlert(err.message || "Could not create organizer account.", "error");
            } finally {
                registerBtn.disabled = false;
                registerBtn.textContent = "Create Organizer Account";
            }
        });
    }
}
