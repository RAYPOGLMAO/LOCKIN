import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import { formatDateTime, relativeTime, titleCase } from "../lib/format.js";
import {
    emptyState,
    field,
    pageHead,
    queryValue,
    refreshView,
    setQuery,
    statCard,
    statusBadge,
    switchField,
} from "../ui/page.js";
import { showToast } from "../ui/toast.js";

const notificationStatuses = ["PENDING", "SENT", "CANCELLED"];

let notifications = [];
let groups = [];
let preferences = null;
let controller = null;

function typeIcon(type) {
    const value = String(type || "").toLowerCase();
    if (value.includes("habit")) {
        return "habits";
    }
    if (value.includes("focus")) {
        return "focus";
    }
    if (value.includes("program")) {
        return "programs";
    }
    return "notifications";
}

function notificationRow(notification) {
    return html`
        <article class="lk-notification">
            <span class="lk-icon-box">${icon(typeIcon(notification.type))}</span>
            <div class="lk-notification__body">
                <p class="lk-notification__message">${notification.message}</p>
                <div class="lk-notification__meta">
                    <span>${titleCase(notification.type)}</span>
                    <span>·</span>
                    <span>
                        ${notification.scheduledAt
                            ? `Scheduled ${formatDateTime(notification.scheduledAt)}`
                            : `Created ${formatDateTime(notification.createdAt)}`}
                    </span>
                    <span>·</span>
                    <span>${relativeTime(notification.createdAt)}</span>
                </div>
            </div>
            ${statusBadge(notification.status)}
        </article>
    `;
}

function filterNotifications() {
    const status = queryValue("status", "ALL");
    const type = queryValue("type");
    const query = queryValue("q").trim().toLowerCase();
    const filtered = notifications.filter((notification) => {
        if (status !== "ALL" && notification.status !== status) {
            return false;
        }
        if (type && notification.type !== type) {
            return false;
        }
        if (!query) {
            return true;
        }
        return `${notification.message} ${notification.type}`.toLowerCase().includes(query);
    });
    return { filtered, status, type, query };
}

function preferencesForm() {
    return html`
        <form class="lk-stack" data-notification-preferences>
            ${switchField({
                label: "Habit reminders",
                name: "habitReminders",
                checked: preferences?.habitReminders ?? true,
                hint: "A quiet nudge when a habit is still open for the day.",
            })}
            ${switchField({
                label: "Focus reminders",
                name: "focusReminders",
                checked: preferences?.focusReminders ?? true,
                hint: "Prompts to begin or complete a focus block.",
            })}
            ${switchField({
                label: "Program reminders",
                name: "programReminders",
                checked: preferences?.programReminders ?? true,
                hint: "Updates about active programs and upcoming tasks.",
            })}
            <div class="lk-form-actions">
                <button class="lk-btn lk-btn--primary" type="submit">Save preferences</button>
                <span class="lk-text-xs lk-muted">
                    ${preferences?.updatedAt ? `Last saved ${relativeTime(preferences.updatedAt)}` : "Using default preferences"}
                </span>
            </div>
        </form>
    `;
}

export async function render({ route }) {
    const [notificationList, preferenceData] = await Promise.all([
        api.get("/api/notifications"),
        api.get("/api/notifications/preferences"),
    ]);
    notifications = notificationList;
    preferences = preferenceData;
    groups = [...new Set(notifications.map((notification) => notification.type).filter(Boolean))].sort();

    const { filtered, status, type, query } = filterNotifications();
    const pending = notifications.filter((notification) => notification.status === "PENDING");
    const sent = notifications.filter((notification) => notification.status === "SENT");
    const cancelled = notifications.filter((notification) => notification.status === "CANCELLED");

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Notifications",
                description: route.description,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "All notifications",
                    icon: "notifications",
                    value: notifications.length,
                    meta: `${groups.length} ${groups.length === 1 ? "type" : "types"}`,
                })}
                ${statCard({
                    label: "Pending",
                    icon: "clock",
                    value: pending.length,
                    meta: "Waiting to be delivered",
                })}
                ${statCard({
                    label: "Sent",
                    icon: "check",
                    value: sent.length,
                    meta: "Delivered by the service",
                })}
                ${statCard({
                    label: "Cancelled",
                    icon: "x",
                    value: cancelled.length,
                    meta: "No longer scheduled",
                })}
            </div>

            <form class="lk-filter-bar" data-notification-filter>
                ${field({
                    label: "Search",
                    name: "q",
                    type: "search",
                    value: query,
                    placeholder: "Search messages…",
                })}
                ${field({
                    label: "Status",
                    name: "status",
                    type: "select",
                    value: status,
                    options: [
                        { value: "ALL", label: "All statuses" },
                        ...notificationStatuses.map((value) => ({ value, label: titleCase(value) })),
                    ],
                })}
                ${field({
                    label: "Type",
                    name: "type",
                    type: "select",
                    value: type,
                    options: [
                        { value: "", label: "All types" },
                        ...groups.map((value) => ({ value, label: titleCase(value) })),
                    ],
                })}
                <div class="lk-filter-bar__actions">
                    <button class="lk-btn lk-btn--secondary" type="submit">${icon("search")} Filter</button>
                    <button class="lk-btn lk-btn--ghost" type="button" data-clear-notification-filter>Reset</button>
                </div>
            </form>

            <div class="lk-split">
                <section class="lk-card" aria-labelledby="notification-feed-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="notification-feed-title">Notification feed</h2>
                            <p class="lk-card__description">Reminders and account messages, exactly as scheduled.</p>
                        </div>
                        <span class="lk-text-xs lk-muted">${filtered.length} shown</span>
                    </div>
                    <div class="lk-card__body">
                        ${notifications.length === 0
                            ? emptyState({
                                  icon: "notifications",
                                  title: "No notifications yet",
                                  text: "Reminders will appear here as they are scheduled for your account.",
                              })
                            : filtered.length === 0
                              ? emptyState({
                                    icon: "search",
                                    title: "No notifications match",
                                    text: "Try a different status, type, or search term.",
                                    action: html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-clear-notification-filter>
                                        Clear filters
                                    </button>`,
                                })
                              : html`<div class="lk-notification-list">${filtered.map(notificationRow)}</div>`}
                    </div>
                </section>

                <section class="lk-card" aria-labelledby="notification-preferences-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="notification-preferences-title">Preferences</h2>
                            <p class="lk-card__description">Choose which reminders are worth interrupting you.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">${preferencesForm()}</div>
                </section>
            </div>
        </section>
    `;
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        (event) => {
            if (event.target.closest("[data-clear-notification-filter]")) {
                setQuery({ q: null, status: null, type: null });
            }
        },
        { signal: controller.signal }
    );

    const filterForm = root.querySelector("[data-notification-filter]");
    filterForm?.addEventListener(
        "submit",
        (event) => {
            event.preventDefault();
            const form = new FormData(filterForm);
            setQuery({
                q: String(form.get("q") || "").trim() || null,
                status: String(form.get("status") || "ALL") === "ALL" ? null : String(form.get("status")),
                type: String(form.get("type") || "") || null,
            });
        },
        { signal: controller.signal }
    );

    const preferencesFormElement = root.querySelector("[data-notification-preferences]");
    preferencesFormElement?.addEventListener(
        "submit",
        async (event) => {
            event.preventDefault();
            const form = new FormData(preferencesFormElement);
            const submit = preferencesFormElement.querySelector('button[type="submit"]');
            submit.disabled = true;
            try {
                await api.put("/api/notifications/preferences", {
                    habitReminders: form.get("habitReminders") === "on",
                    focusReminders: form.get("focusReminders") === "on",
                    programReminders: form.get("programReminders") === "on",
                });
                showToast("Notification preferences saved.");
                refreshView();
            } catch (error) {
                showToast(error.message, { variant: "danger" });
                submit.disabled = false;
            }
        },
        { signal: controller.signal }
    );
}

export function unmount() {
    controller?.abort();
    controller = null;
    notifications = [];
    groups = [];
    preferences = null;
}
