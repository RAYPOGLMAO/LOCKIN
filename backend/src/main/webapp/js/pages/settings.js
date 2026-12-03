import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import { formatDate, formatDateTime, initials, relativeTime } from "../lib/format.js";
import { openDialog } from "../ui/dialog.js";
import { field, formGrid, pageHead, refreshView, switchField } from "../ui/page.js";
import { showToast } from "../ui/toast.js";

let user = null;
let preferences = null;
let controller = null;

function syncShell(updated) {
    const meta = document.querySelector('meta[name="lockin-user"]');
    if (meta) {
        meta.setAttribute("content", updated.username);
    }
    document.querySelectorAll(".lk-profile-button__name").forEach((element) => {
        element.textContent = updated.username;
    });
    document.querySelectorAll(".lk-profile-button .lk-avatar").forEach((element) => {
        element.textContent = initials(updated.username);
    });
    const email = document.querySelector(".lk-menu__label strong");
    if (email) {
        email.textContent = updated.email;
    }
}

function profileForm() {
    openDialog({
        title: "Edit profile",
        description: "The name and address attached to this workspace.",
        submitLabel: "Save profile",
        body: formGrid(html`
            ${field({
                label: "Username",
                name: "username",
                value: user.username,
                required: true,
                max: "30",
                autocomplete: "username",
                hint: "3–30 letters, digits, or underscores.",
            })}
            ${field({
                label: "Email",
                name: "email",
                type: "email",
                value: user.email,
                required: true,
                max: "120",
                autocomplete: "email",
            })}
            <div class="lk-form-grid__full">
                <p class="lk-form-note">Your username is the name shown in the workspace. Your email is used for sign-in.</p>
            </div>
        `),
        onSubmit: async (form) => {
            const username = String(form.get("username") || "").trim();
            const email = String(form.get("email") || "").trim();
            if (!/^[A-Za-z0-9_]{3,30}$/.test(username)) {
                throw new Error("Username must be 3–30 letters, digits, or underscores.");
            }
            const updated = await api.put("/api/users/me", { username, email });
            user = updated;
            syncShell(updated);
            showToast("Profile updated.");
            refreshView();
        },
    });
}

function passwordForm() {
    openDialog({
        title: "Change password",
        description: "Choose a password you do not use anywhere else.",
        submitLabel: "Change password",
        body: formGrid(html`
            <div class="lk-form-grid__full">
                ${field({
                    label: "Current password",
                    name: "currentPassword",
                    type: "password",
                    required: true,
                    autocomplete: "current-password",
                })}
            </div>
            ${field({
                label: "New password",
                name: "newPassword",
                type: "password",
                required: true,
                autocomplete: "new-password",
                hint: "At least 8 characters.",
            })}
            ${field({
                label: "Confirm new password",
                name: "confirmPassword",
                type: "password",
                required: true,
                autocomplete: "new-password",
            })}
            <div class="lk-form-grid__full">
                <p class="lk-form-note">Changing your password keeps this session signed in.</p>
            </div>
        `),
        onSubmit: async (form) => {
            const currentPassword = String(form.get("currentPassword") || "");
            const newPassword = String(form.get("newPassword") || "");
            const confirmPassword = String(form.get("confirmPassword") || "");
            if (newPassword.length < 8) {
                throw new Error("The new password must be at least 8 characters.");
            }
            if (newPassword !== confirmPassword) {
                throw new Error("The new passwords do not match.");
            }
            await api.put("/api/users/me", { currentPassword, newPassword });
            showToast("Password changed.");
            refreshView();
        },
    });
}

function preferencesForm() {
    return html`
        <form class="lk-stack" data-settings-preferences>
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
                    ${preferences?.updatedAt ? `Last saved ${relativeTime(preferences.updatedAt)}` : "Using defaults"}
                </span>
            </div>
        </form>
    `;
}

function detailRow(label, value) {
    return html`
        <div class="lk-detail-row">
            <span class="lk-detail-row__label">${label}</span>
            <span class="lk-detail-row__value">${value}</span>
        </div>
    `;
}

function workspaceRow(label, value, href = "") {
    return html`
        <div class="lk-detail-row">
            <span class="lk-detail-row__label">${label}</span>
            ${href
                ? html`<a class="lk-detail-row__value lk-link" href="${href}" data-link>${value} ${icon("arrow-right")}</a>`
                : html`<span class="lk-detail-row__value">${value}</span>`}
        </div>
    `;
}

export async function render({ route }) {
    const [profile, prefs, habits, goals, enrollments, journal] = await Promise.all([
        api.get("/api/users/me"),
        api.get("/api/notifications/preferences"),
        api.get("/api/habits"),
        api.get("/api/goals"),
        api.get("/api/enrollments"),
        api.get("/api/journal", { query: { page: 1, size: 1 } }),
    ]);
    user = profile;
    preferences = prefs;
    const activeGoals = goals.filter((goal) => goal.status === "ACTIVE").length;
    const activePrograms = enrollments.filter((enrollment) => enrollment.status === "ACTIVE").length;

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Settings",
                description: route.description,
                actions: html`
                    <button class="lk-btn lk-btn--primary" type="button" data-edit-profile>${icon("edit")} Edit profile</button>
                `,
            })}

            <div class="lk-split">
                <div class="lk-stack">
                    <section class="lk-card lk-profile-card" aria-labelledby="profile-title">
                        <div class="lk-profile-head">
                            <span class="lk-avatar lk-avatar--xl">${initials(user.username)}</span>
                            <div>
                                <h2 class="lk-card__title" id="profile-title">${user.username}</h2>
                                <p class="lk-card__description">${user.email}</p>
                            </div>
                        </div>
                        <div class="lk-detail-list">
                            ${detailRow("Username", user.username)}
                            ${detailRow("Email", user.email)}
                            ${detailRow("Member since", formatDate(user.createdAt))}
                            ${detailRow("Last updated", formatDateTime(user.updatedAt))}
                        </div>
                        <div class="lk-cluster">
                            <button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-edit-profile>${icon("edit")} Edit profile</button>
                            <button class="lk-btn lk-btn--quiet lk-btn--sm" type="button" data-change-password>${icon("settings")} Change password</button>
                        </div>
                    </section>

                    <section class="lk-card" aria-labelledby="workspace-title">
                        <div class="lk-card__head">
                            <div>
                                <h2 class="lk-card__title" id="workspace-title">Workspace</h2>
                                <p class="lk-card__description">A quick inventory of what lives in this account.</p>
                            </div>
                        </div>
                        <div class="lk-card__body">
                            <div class="lk-detail-list">
                                ${workspaceRow("Habits", `${habits.length} total`, "/app/habits")}
                                ${workspaceRow("Active goals", `${activeGoals} active`, "/app/goals")}
                                ${workspaceRow("Active programs", `${activePrograms} in progress`, "/app/programs")}
                                ${workspaceRow("Journal entries", `${journal.total} saved`, "/app/journal")}
                            </div>
                        </div>
                    </section>
                </div>

                <div class="lk-stack">
                    <section class="lk-card" aria-labelledby="settings-notifications-title">
                        <div class="lk-card__head">
                            <div>
                                <h2 class="lk-card__title" id="settings-notifications-title">Notifications</h2>
                                <p class="lk-card__description">Keep only the reminders that earn their interruption.</p>
                            </div>
                        </div>
                        <div class="lk-card__body">${preferencesForm()}</div>
                    </section>

                    <section class="lk-card" aria-labelledby="security-title">
                        <div class="lk-card__head">
                            <div>
                                <h2 class="lk-card__title" id="security-title">Security</h2>
                                <p class="lk-card__description">Protect the account behind the record.</p>
                            </div>
                        </div>
                        <div class="lk-card__body lk-stack">
                            <p class="lk-text-sm lk-muted">
                                Use a password you do not reuse elsewhere. Changing it will not sign out this session.
                            </p>
                            <button class="lk-btn lk-btn--secondary" type="button" data-change-password>${icon("settings")} Change password</button>
                        </div>
                    </section>
                </div>
            </div>
        </section>
    `;
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        (event) => {
            if (event.target.closest("[data-edit-profile]")) {
                profileForm();
                return;
            }
            if (event.target.closest("[data-change-password]")) {
                passwordForm();
            }
        },
        { signal: controller.signal }
    );

    const preferencesFormElement = root.querySelector("[data-settings-preferences]");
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
    user = null;
    preferences = null;
}
