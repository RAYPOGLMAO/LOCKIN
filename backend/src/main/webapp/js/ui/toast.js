import { icon } from "../lib/icons.js";

const variantIcons = {
    success: "check",
    danger: "alert",
    gold: "info",
    info: "info",
};

function getRegion() {
    let region = document.getElementById("toast-region");
    if (!region) {
        region = document.createElement("div");
        region.id = "toast-region";
        region.className = "lk-toast-region";
        region.setAttribute("role", "status");
        region.setAttribute("aria-live", "polite");
        document.body.append(region);
    }
    return region;
}

export function showToast(message, { variant = "success", duration = 4200 } = {}) {
    const region = getRegion();
    const toast = document.createElement("div");
    toast.className = `lk-toast lk-toast--${variant}`;
    toast.innerHTML = icon(variantIcons[variant] || "info");
    toast.append(document.createTextNode(message));
    region.append(toast);

    let timer = window.setTimeout(dismiss, duration);

    function dismiss() {
        window.clearTimeout(timer);
        toast.classList.add("is-leaving");
        window.setTimeout(() => toast.remove(), 220);
    }

    toast.addEventListener("mouseenter", () => window.clearTimeout(timer));
    toast.addEventListener("mouseleave", () => {
        timer = window.setTimeout(dismiss, 1800);
    });
    toast.addEventListener("click", dismiss);

    return dismiss;
}
