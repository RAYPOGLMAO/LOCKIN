import { $, $$, html, setHtml } from "./lib/dom.js";
import { icon } from "./lib/icons.js";
import { loadingPage } from "./ui/page.js";

const contextPath = document.querySelector('meta[name="lockin-context"]')?.content || "";
const defaultPath = "/app/dashboard";

const routeList = [
    {
        path: "/app/dashboard",
        title: "Dashboard",
        section: "Overview",
        kicker: "Your day, composed",
        description:
            "A calm view of the habits, focus, and commitments that matter today.",
        icon: "home",
        module: () => import("./pages/dashboard.js"),
        next: "The overview will compose today's habits, focus, goals, and signals into one clear starting point.",
    },
    {
        path: "/app/habits",
        title: "Habits",
        section: "Practice",
        kicker: "Kept, not perfect",
        description:
            "Build repeatable routines and see the rhythm you are creating over time.",
        icon: "habits",
        module: () => import("./pages/habits.js"),
        next: "Habit creation, daily completion, category filters, streaks, and completion history will connect here.",
    },
    {
        path: "/app/focus",
        title: "Focus",
        section: "Practice",
        kicker: "Attention, protected",
        description:
            "Give deep work a defined beginning, a clean middle, and a record worth keeping.",
        icon: "focus",
        module: () => import("./pages/focus.js"),
        next: "The focus timer, session notes, interruption counts, and focus statistics will connect here.",
    },
    {
        path: "/app/journal",
        title: "Journal",
        section: "Practice",
        kicker: "A record of the work",
        description:
            "Capture the day honestly, notice what is changing, and keep a private trail of reflection.",
        icon: "journal",
        module: () => import("./pages/journal.js"),
        next: "Dated entries, prompts, mood and energy fields, and reflection history will connect here.",
    },
    {
        path: "/app/goals",
        title: "Goals",
        section: "Plan",
        kicker: "Direction over drift",
        description:
            "Turn intention into measurable targets with dates, progress, and a visible finish line.",
        icon: "goals",
        module: () => import("./pages/goals.js"),
        next: "Goal targets, progress, status, deadlines, and completion controls will connect here.",
    },
    {
        path: "/app/programs",
        title: "Programs",
        section: "Plan",
        kicker: "A path with structure",
        description:
            "Follow structured programs, work through their tasks, and keep momentum from one step to the next.",
        icon: "programs",
        module: () => import("./pages/programs.js"),
        next: "Program discovery, enrollment, ordered tasks, and task completion will connect here.",
    },
    {
        path: "/app/restrictions",
        title: "Restrictions",
        section: "Plan",
        kicker: "Boundaries that hold",
        description:
            "Define the windows and limits that protect your attention from the things that fragment it.",
        icon: "restrictions",
        module: () => import("./pages/restrictions.js"),
        next: "Restriction schedules, blocked windows, active status, and day-of-week controls will connect here.",
    },
    {
        path: "/app/analytics",
        title: "Analytics",
        section: "Insights",
        kicker: "See the pattern",
        description:
            "Read the evidence of your practice without reducing the work to a single number.",
        icon: "analytics",
        module: () => import("./pages/analytics.js"),
        next: "Completion trends, focus totals, goal progress, and cross-module insights will connect here.",
    },
    {
        path: "/app/usage",
        title: "Usage",
        section: "Insights",
        kicker: "Know the cost",
        description:
            "Track where attention goes and compare daily usage against the limits you have chosen.",
        icon: "usage",
        module: () => import("./pages/usage.js"),
        next: "Daily usage records, app totals, limit comparisons, and usage history will connect here.",
    },
    {
        path: "/app/notifications",
        title: "Notifications",
        section: "Account",
        kicker: "Only what matters",
        description:
            "Keep reminders, milestones, and account messages in one quiet, readable place.",
        icon: "notifications",
        module: () => import("./pages/notifications.js"),
        next: "The notification feed, filters, and read state will connect here.",
    },
    {
        path: "/app/settings",
        title: "Settings",
        section: "Account",
        kicker: "Make it yours",
        description:
            "Manage your profile, preferences, and the defaults that shape your workspace.",
        icon: "settings",
        module: () => import("./pages/settings.js"),
        next: "Profile details, notification preferences, appearance settings, and account controls will connect here.",
    },
];

const routes = new Map(routeList.map((route) => [route.path, route]));
let renderVersion = 0;
let started = false;
let activePage = null;

function normalizePath(path) {
    let normalized = path.startsWith("/") ? path : `/${path}`;
    if (normalized.length > 1 && normalized.endsWith("/")) {
        normalized = normalized.slice(0, -1);
    }
    return normalized;
}

function appPathFromPathname(pathname) {
    const normalized = normalizePath(pathname);
    if (!contextPath) {
        return normalized;
    }
    if (normalized === contextPath) {
        return "/";
    }
    if (normalized.startsWith(`${contextPath}/`)) {
        return normalized.slice(contextPath.length);
    }
    return normalized;
}

function currentAppPath() {
    return appPathFromPathname(window.location.pathname);
}

function appHref(path) {
    return `${contextPath}${path}`;
}

function updateChrome(route) {
    const section = $("[data-page-section]");
    if (section) {
        section.textContent = route ? route.section : "Not found";
    }

    document.title = route ? `${route.title} · LOCKIN` : "Page not found · LOCKIN";

    const activePath = route ? route.path : currentAppPath();
    $$("a.lk-nav__link, a.lk-mobile-nav__link").forEach((link) => {
        const url = new URL(link.href, window.location.href);
        const linkPath = normalizePath(appPathFromPathname(url.pathname));
        if (linkPath === activePath) {
            link.setAttribute("aria-current", "page");
        } else {
            link.removeAttribute("aria-current");
        }
    });
}

function placeholder(route) {
    return html`
        <section class="lk-page" aria-labelledby="page-title">
            <div class="lk-page-head">
                <div class="lk-page-head__copy">
                    <p class="lk-page-head__kicker">${route.kicker}</p>
                    <h1 class="lk-page-head__title" id="page-title">${route.title}</h1>
                    <p class="lk-page-head__description">${route.description}</p>
                </div>
            </div>
            <div class="lk-placeholder">
                <div class="lk-placeholder__mark">${icon(route.icon)}</div>
                <div class="lk-stack">
                    <span class="lk-badge lk-badge--gold">Foundation in place</span>
                    <h2 class="lk-placeholder__title">This space is ready for its data layer.</h2>
                    <p class="lk-placeholder__text">${route.next}</p>
                </div>
                <div class="lk-placeholder__lines" aria-hidden="true">
                    <span class="lk-skeleton"></span>
                    <span class="lk-skeleton"></span>
                    <span class="lk-skeleton"></span>
                </div>
                <div class="lk-cluster">
                    <a class="lk-btn lk-btn--secondary" href="${appHref("/dashboard")}">
                        Open classic dashboard
                    </a>
                    <span class="lk-badge">Preview shell</span>
                </div>
            </div>
        </section>
    `;
}

function notFound(path) {
    return html`
        <section class="lk-page lk-page--narrow" aria-labelledby="page-title">
            <div class="lk-page-head">
                <div class="lk-page-head__copy">
                    <p class="lk-page-head__kicker">Uncharted</p>
                    <h1 class="lk-page-head__title" id="page-title">Page not found</h1>
                    <p class="lk-page-head__description">
                        There is no workspace at ${path}. Return to the overview and continue from there.
                    </p>
                </div>
            </div>
            <div class="lk-empty">
                <span class="lk-empty__icon">${icon("search")}</span>
                <p class="lk-empty__title">This path does not exist</p>
                <p class="lk-empty__text">The address may be outdated, or the page may not be part of this workspace yet.</p>
                <div class="lk-empty__action">
                    <a class="lk-btn lk-btn--primary" href="${appHref(defaultPath)}" data-link>
                        Return to overview
                    </a>
                </div>
            </div>
        </section>
    `;
}

function errorPage(error) {
    return html`
        <section class="lk-page lk-page--narrow" aria-labelledby="page-title">
            <div class="lk-page-head">
                <div class="lk-page-head__copy">
                    <p class="lk-page-head__kicker">Interrupted</p>
                    <h1 class="lk-page-head__title" id="page-title">This view could not load</h1>
                    <p class="lk-page-head__description">
                        The workspace shell is still running, but this page failed to render.
                    </p>
                </div>
            </div>
            <div class="lk-error-state">
                <span class="lk-error-state__icon">${icon("alert")}</span>
                <p class="lk-error-state__title">Something went wrong</p>
                <p class="lk-error-state__text">${error?.message || "Please try again."}</p>
                <div class="lk-error-state__action">
                    <button class="lk-btn lk-btn--secondary" type="button" data-retry>
                        Try again
                    </button>
                </div>
            </div>
        </section>
    `;
}

function disposeActivePage() {
    if (!activePage) {
        return;
    }
    const page = activePage;
    activePage = null;
    try {
        page.module?.unmount?.(page.root);
    } catch (error) {
        console.error("Failed to clean up page", error);
    }
}

async function render(path, { focus = false } = {}) {
    const version = ++renderVersion;
    const route = routes.get(normalizePath(path));
    const view = $("#app-view");

    if (!view) {
        return;
    }

    updateChrome(route);
    disposeActivePage();
    view.setAttribute("aria-busy", "true");

    let content = null;
    let pageState = null;

    try {
        if (route?.module) {
            setHtml(view, loadingPage(route));
            const module = await route.module();
            if (version !== renderVersion) {
                return;
            }
            content = await module.render({ route, path });
            if (version !== renderVersion) {
                return;
            }
            pageState = { module, root: view };
        } else {
            content = route ? placeholder(route) : notFound(path);
        }
    } catch (error) {
        if (version !== renderVersion) {
            return;
        }
        content = errorPage(error);
        pageState = null;
    }

    if (!content) {
        return;
    }

    setHtml(view, content);
    if (pageState) {
        activePage = pageState;
        if (typeof pageState.module.mount === "function") {
            try {
                await pageState.module.mount(view, { route, path });
            } catch (error) {
                console.error("Failed to mount page", error);
            }
        }
    }

    if (version !== renderVersion) {
        if (activePage === pageState) {
            disposeActivePage();
        }
        return;
    }

    view.setAttribute("aria-busy", "false");
    view.classList.remove("is-entering");
    void view.offsetWidth;
    view.classList.add("is-entering");

    if (focus) {
        window.scrollTo({ top: 0, behavior: "auto" });
        view.focus({ preventScroll: true });
    }
}

function navigate(path, { focus = true } = {}) {
    const normalized = normalizePath(path);
    window.history.pushState({}, "", appHref(normalized));
    document.dispatchEvent(new CustomEvent("lockin:navigate"));
    render(normalized, { focus });
}

export function startRouter() {
    if (started) {
        return;
    }
    started = true;

    document.addEventListener("click", (event) => {
        const link = event.target.closest("a[data-link]");
        if (!link) {
            return;
        }
        if (
            event.defaultPrevented ||
            event.button !== 0 ||
            event.metaKey ||
            event.ctrlKey ||
            event.shiftKey ||
            event.altKey
        ) {
            return;
        }

        const url = new URL(link.href, window.location.href);
        if (url.origin !== window.location.origin) {
            return;
        }

        const path = appPathFromPathname(url.pathname);
        if (!path.startsWith("/app")) {
            return;
        }

        event.preventDefault();

        if (path === currentAppPath() && url.search === window.location.search) {
            document.dispatchEvent(new CustomEvent("lockin:navigate"));
            return;
        }

        window.history.pushState({}, "", url);
        document.dispatchEvent(new CustomEvent("lockin:navigate"));
        render(path, { focus: true });
    });

    window.addEventListener("popstate", () => {
        document.dispatchEvent(new CustomEvent("lockin:navigate"));
        render(currentAppPath());
    });

    document.addEventListener("click", (event) => {
        if (!event.target.closest("[data-retry]")) {
            return;
        }
        render(currentAppPath(), { focus: true });
    });

    document.addEventListener("lockin:refresh", () => {
        render(currentAppPath());
    });

    const initialPath = currentAppPath();
    if (!initialPath.startsWith("/app")) {
        window.history.replaceState({}, "", appHref(defaultPath));
        render(defaultPath);
        return;
    }

    render(initialPath);
}

export { navigate };
