document.querySelectorAll("[data-password-toggle]").forEach((button) => {
    const input = document.getElementById(button.getAttribute("data-password-toggle"));
    if (!input) {
        return;
    }

    button.addEventListener("click", () => {
        const reveal = input.type === "password";
        input.type = reveal ? "text" : "password";
        button.textContent = reveal ? "Hide" : "Show";
        button.setAttribute("aria-pressed", String(reveal));
    });
});

document.querySelectorAll("[data-auth-form]").forEach((form) => {
    form.addEventListener("submit", () => {
        if (!form.checkValidity()) {
            return;
        }

        const button = form.querySelector('button[type="submit"]');
        if (!button) {
            return;
        }

        const original = button.textContent;
        button.disabled = true;
        button.textContent = button.dataset.submitLabel || "Please wait...";

        window.setTimeout(() => {
            button.disabled = false;
            button.textContent = original;
        }, 8000);
    });
});
