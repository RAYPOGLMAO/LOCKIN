import { $, $$, focusableElements } from "./lib/dom.js";
import { startRouter } from "./router.js";
import { showToast } from "./ui/toast.js";

const contextPath = document.querySelector('meta[name="lockin-context"]')?.content || "";
const shell = $("#app-shell");
const frame = $("#app-frame");
const sidebar = $("#app-sidebar");
const backdrop = $("#sidebar-backdrop");
const mobileNav = $(".lk-mobile-nav");
const mobileQuery = window.matchMedia("(max-width: 1120px)");
const menuButtons = $$("[data-menu-button]");
const menus = $$("[data-menu]");
const closeSidebarButton = $(".lk-sidebar__close");

let sidebarOpener = null;
let lastMenuButton = null;
let redirecting = false;

function isSidebarOpen() {
    return shell?.classList.contains("is-sidebar-open") || false;
}

function syncSidebarExpanded() {
    $$('[data-action="open-sidebar"]').forEach((button) => {
        button.setAttribute("aria-expanded", String(isSidebarOpen()));
    });
}

function anyMenuOpen() {
    return menus.some((menu) => !menu.hidden);
}

function closeMenus() {
    menus.forEach((menu) => {
        menu.hidden = true;
    });
    menuButtons.forEach((button) => {
        button.setAttribute("aria-expanded", "false");
    });
}

function openMenu(button) {
    const menu = document.getElementById(button.getAttribute("aria-controls"));
    if (!menu) {
        return;
    }
    closeMenus();
    menu.hidden = false;
    button.setAttribute("aria-expanded", "true");
    lastMenuButton = button;
}

function closeSidebar({ restoreFocus = true } = {}) {
    if (!isSidebarOpen()) {
        if (sidebar && mobileQuery.matches) {
            sidebar.inert = true;
        }
        return;
    }

    shell.classList.remove("is-sidebar-open");
    document.body.classList.remove("lk-scroll-locked");
    if (backdrop) {
        backdrop.hidden = true;
    }
    if (frame) {
        frame.inert = false;
    }
    if (mobileNav) {
        mobileNav.inert = false;
    }
    if (sidebar) {
        sidebar.inert = mobileQuery.matches;
    }

    syncSidebarExpanded();

    if (restoreFocus && sidebarOpener instanceof HTMLElement) {
        sidebarOpener.focus();
    }
    sidebarOpener = null;
}

function openSidebar(opener) {
    if (!shell || !mobileQuery.matches) {
        return;
    }

    closeMenus();
    sidebarOpener = opener instanceof HTMLElement ? opener : null;
    shell.classList.add("is-sidebar-open");
    document.body.classList.add("lk-scroll-locked");
    if (backdrop) {
        backdrop.hidden = false;
    }
    if (frame) {
        frame.inert = true;
    }
    if (mobileNav) {
        mobileNav.inert = true;
    }
    if (sidebar) {
        sidebar.inert = false;
    }

    syncSidebarExpanded();
    closeSidebarButton?.focus();
}

function syncResponsiveSidebar() {
    if (!sidebar) {
        return;
    }
    if (mobileQuery.matches) {
        if (!isSidebarOpen()) {
            sidebar.inert = true;
        }
    } else {
        closeSidebar({ restoreFocus: false });
        sidebar.inert = false;
    }
}

menuButtons.forEach((button) => {
    button.addEventListener("click", (event) => {
        event.stopPropagation();
        const expanded = button.getAttribute("aria-expanded") === "true";
        if (expanded) {
            closeMenus();
            button.focus();
        } else {
            openMenu(button);
        }
    });

    button.addEventListener("keydown", (event) => {
        if (event.key !== "ArrowDown") {
            return;
        }
        event.preventDefault();
        openMenu(button);
        const menu = document.getElementById(button.getAttribute("aria-controls"));
        menu?.querySelector("a, button")?.focus();
    });
});

document.addEventListener("click", (event) => {
    const opener = event.target.closest('[data-action="open-sidebar"]');
    if (opener) {
        event.preventDefault();
        openSidebar(opener);
        return;
    }

    if (event.target.closest('[data-action="close-sidebar"]')) {
        closeSidebar();
        return;
    }

    if (!event.target.closest(".lk-popover")) {
        closeMenus();
    }
});

document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
        if (anyMenuOpen()) {
            closeMenus();
            lastMenuButton?.focus();
            return;
        }
        if (isSidebarOpen()) {
            closeSidebar();
        }
        return;
    }

    if (event.key !== "Tab" || !isSidebarOpen() || !sidebar) {
        return;
    }

    const focusable = focusableElements(sidebar);
    if (focusable.length === 0) {
        return;
    }

    const first = focusable[0];
    const last = focusable[focusable.length - 1];

    if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
    }
});

document.addEventListener("lockin:navigate", () => {
    closeMenus();
    closeSidebar({ restoreFocus: false });
});

document.addEventListener("lockin:unauthorized", () => {
    if (redirecting) {
        return;
    }
    redirecting = true;
    showToast("Your session expired. Taking you back to sign in.", {
        variant: "danger",
        duration: 5000,
    });
    window.setTimeout(() => {
        window.location.assign(`${contextPath}/login`);
    }, 1100);
});

document.addEventListener("lockin:toast", (event) => {
    if (event.detail?.message) {
        showToast(event.detail.message, event.detail);
    }
});

mobileQuery.addEventListener("change", () => {
    closeMenus();
    syncResponsiveSidebar();
});

const todayLabel = $("#today-label");
if (todayLabel) {
    todayLabel.textContent = new Intl.DateTimeFormat(undefined, {
        weekday: "long",
        month: "long",
        day: "numeric",
    }).format(new Date());
}

syncResponsiveSidebar();
startRouter();
