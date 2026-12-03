import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import { formatDuration, formatTimeOfDay, pluralize, titleCase } from "../lib/format.js";
import { confirmAction, openDialog } from "../ui/dialog.js";
import {
    badge,
    emptyState,
    field,
    formGrid,
    pageHead,
    queryValue,
    refreshView,
    removeQuery,
    setQuery,
    statCard,
    statusBadge,
    switchField,
} from "../ui/page.js";
import { showToast } from "../ui/toast.js";

const restrictionTypes = ["SCHEDULED", "DAILY_LIMIT", "FOCUS", "STRICT"];
const days = [
    ["MON", "Mon"],
    ["TUE", "Tue"],
    ["WED", "Wed"],
    ["THU", "Thu"],
    ["FRI", "Fri"],
    ["SAT", "Sat"],
    ["SUN", "Sun"],
];

let currentRules = [];
let controller = null;

function dayLabel(value) {
    const list = String(value || "")
        .split(",")
        .filter(Boolean);
    if (list.length === 7) {
        return "Every day";
    }
    if (list.length === 5 && ["MON", "TUE", "WED", "THU", "FRI"].every((day) => list.includes(day))) {
        return "Weekdays";
    }
    return list
        .map((day) => days.find((entry) => entry[0] === day)?.[1] || day)
        .join(", ");
}

function scheduleLine(schedule) {
    return html`
        <div class="lk-schedule-line">
            <span class="lk-schedule-line__time">${formatTimeOfDay(schedule.startTime)} – ${formatTimeOfDay(schedule.endTime)}</span>
            <span>${dayLabel(schedule.daysOfWeek)}</span>
            ${!schedule.enabled ? badge("Paused", "info") : ""}
        </div>
    `;
}

function ruleCard(rule) {
    const schedules = rule.schedules || [];
    return html`
        <article class="lk-rule-card">
            <div class="lk-rule-card__head">
                <div>
                    <h2 class="lk-rule-card__title">${rule.applicationIdentifier}</h2>
                    <p class="lk-rule-card__description">
                        ${rule.dailyLimitMinutes != null
                            ? `${formatDuration(rule.dailyLimitMinutes * 60)} daily limit`
                            : "Attention-protection rule"}
                    </p>
                </div>
                <div class="lk-cluster">
                    ${statusBadge(rule.restrictionType)}
                    ${rule.enabled ? badge("Enabled", "success") : badge("Paused", "info")}
                </div>
            </div>
            <div class="lk-rule-card__body">
                ${schedules.length
                    ? html`<div class="lk-schedule-list">${schedules.map(scheduleLine)}</div>`
                    : html`<p class="lk-text-xs lk-muted">No active time windows. This rule is enforced by the Android client while enabled.</p>`}
                ${rule.dailyLimitMinutes != null
                    ? html`<div class="lk-spread lk-text-xs">
                          <span class="lk-muted">Daily allowance</span>
                          <strong>${formatDuration(rule.dailyLimitMinutes * 60)}</strong>
                      </div>`
                    : ""}
            </div>
            <div class="lk-rule-card__foot">
                <button class="lk-btn lk-btn--quiet lk-btn--sm" type="button" data-toggle-rule="${rule.id}">
                    ${icon(rule.enabled ? "pause" : "play")} ${rule.enabled ? "Pause" : "Enable"}
                </button>
                <div class="lk-cluster">
                    <button class="lk-btn lk-btn--quiet lk-btn--sm" type="button" data-edit-rule="${rule.id}">
                        ${icon("edit")} Edit
                    </button>
                    <button
                        class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm"
                        type="button"
                        data-delete-rule="${rule.id}"
                        aria-label="Delete ${rule.applicationIdentifier} restriction"
                        title="Delete rule"
                    >
                        ${icon("trash")}
                    </button>
                </div>
            </div>
        </article>
    `;
}

function scheduleMarkup(schedule = {}) {
    const selectedDays = new Set(String(schedule.daysOfWeek || "MON,TUE,WED,THU,FRI").split(","));
    return html`
        <div class="lk-schedule-editor" data-schedule-editor>
            <div class="lk-schedule-editor__top">
                <span class="lk-field__label">Window</span>
                <button type="button" class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm" data-remove-schedule aria-label="Remove schedule">
                    ${icon("x")}
                </button>
            </div>
            <div class="lk-schedule-editor__times">
                <label class="lk-field">
                    <span class="lk-field__label">Start</span>
                    <input class="lk-input" type="time" data-schedule-start value="${schedule.startTime || "09:00"}">
                </label>
                <label class="lk-field">
                    <span class="lk-field__label">End</span>
                    <input class="lk-input" type="time" data-schedule-end value="${schedule.endTime || "17:00"}">
                </label>
            </div>
            <div class="lk-day-grid">
                ${days.map(
                    ([value, label]) => html`
                        <label class="lk-day-chip">
                            <input type="checkbox" data-schedule-day value="${value}" ${selectedDays.has(value) ? "checked" : ""}>
                            <span>${label}</span>
                        </label>
                    `
                )}
            </div>
            <label class="lk-switch-row">
                <span class="lk-switch">
                    <input type="checkbox" data-schedule-enabled ${schedule.enabled === false ? "" : "checked"}>
                    <span class="lk-switch__track" aria-hidden="true"></span>
                </span>
                <span>
                    <span class="lk-switch-row__label">Window enabled</span>
                </span>
            </label>
        </div>
    `;
}

function readSchedules(dialog, restrictionType) {
    const editors = [...dialog.querySelectorAll("[data-schedule-editor]")];
    const schedules = [];
    for (const editor of editors) {
        const startTime = editor.querySelector("[data-schedule-start]").value;
        const endTime = editor.querySelector("[data-schedule-end]").value;
        const selectedDays = [...editor.querySelectorAll("[data-schedule-day]:checked")].map((input) => input.value);
        const enabled = editor.querySelector("[data-schedule-enabled]").checked;
        const empty = !startTime && !endTime && selectedDays.length === 0;
        if (empty) {
            continue;
        }
        if (!startTime || !endTime) {
            throw new Error("Schedule start and end times are required.");
        }
        if (startTime === endTime) {
            throw new Error("Schedule start and end times must differ.");
        }
        if (selectedDays.length === 0) {
            throw new Error("Choose at least one day for each schedule.");
        }
        schedules.push({
            startTime,
            endTime,
            daysOfWeek: selectedDays.join(","),
            enabled,
        });
    }
    if (restrictionType === "SCHEDULED" && schedules.length === 0) {
        throw new Error("At least one schedule is required for a scheduled restriction.");
    }
    return schedules;
}

function restrictionForm(existing) {
    const isEdit = Boolean(existing);
    const dialog = openDialog({
        title: isEdit ? "Edit restriction" : "Create a restriction",
        description:
            "These rules are stored here and enforced by the LOCKIN Android client on your device.",
        wide: true,
        submitLabel: isEdit ? "Save changes" : "Create restriction",
        body: html`
            ${formGrid(html`
                ${field({
                    label: "Application identifier",
                    name: "applicationIdentifier",
                    value: existing?.applicationIdentifier || "",
                    required: true,
                    placeholder: "com.instagram.android",
                    max: "255",
                    hint: "Use the Android package name or the identifier your device sends.",
                })}
                ${field({
                    label: "Restriction type",
                    name: "restrictionType",
                    type: "select",
                    value: existing?.restrictionType || "SCHEDULED",
                    options: restrictionTypes.map((type) => ({ value: type, label: titleCase(type) })),
                })}
                ${field({
                    label: "Daily limit (minutes)",
                    name: "dailyLimitMinutes",
                    type: "number",
                    value: existing?.dailyLimitMinutes != null ? String(existing.dailyLimitMinutes) : "",
                    min: "1",
                    max: "1440",
                    step: "1",
                    hint: "Required for Daily limit rules; optional otherwise.",
                })}
                <div class="lk-form-grid__full">
                    ${switchField({
                        label: "Rule enabled",
                        name: "enabled",
                        checked: existing ? existing.enabled : true,
                        hint: "Paused rules remain saved but are not applied by the client.",
                    })}
                </div>
            `)}
            <div class="lk-form-section">
                <div class="lk-form-section__head">
                    <div>
                        <p class="lk-form-section__title">Time windows</p>
                        <p class="lk-field__hint">Required for Scheduled restrictions. Optional for other types.</p>
                    </div>
                    <button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-add-schedule>
                        ${icon("plus")} Add window
                    </button>
                </div>
                <div data-schedule-list></div>
            </div>
        `,
        onSubmit: async (form, currentDialog) => {
            const restrictionType = String(form.get("restrictionType") || "SCHEDULED");
            const limit = String(form.get("dailyLimitMinutes") || "").trim();
            if (restrictionType === "DAILY_LIMIT" && (!limit || Number(limit) <= 0)) {
                throw new Error("A positive daily limit is required for a Daily limit restriction.");
            }
            const schedules = readSchedules(currentDialog, restrictionType);
            const payload = {
                applicationIdentifier: String(form.get("applicationIdentifier") || "").trim(),
                restrictionType,
                dailyLimitMinutes: limit ? Number(limit) : null,
                enabled: form.get("enabled") === "on",
                schedules,
            };
            if (isEdit) {
                await api.put(`/api/restrictions/${existing.id}`, payload);
                showToast("Restriction updated.");
            } else {
                await api.post("/api/restrictions", payload);
                showToast("Restriction created.");
            }
            refreshView();
        },
    });

    const list = dialog.querySelector("[data-schedule-list]");
    const existingSchedules = existing?.schedules?.length
        ? existing.schedules
        : existing?.restrictionType === "SCHEDULED" || !existing
          ? [{}]
          : [];
    existingSchedules.forEach((schedule) => {
        list.insertAdjacentHTML("beforeend", scheduleMarkup(schedule).value);
    });

    dialog.querySelector("[data-add-schedule]")?.addEventListener("click", () => {
        list.insertAdjacentHTML("beforeend", scheduleMarkup().value);
    });

    list.addEventListener("click", (event) => {
        const remove = event.target.closest("[data-remove-schedule]");
        if (remove) {
            remove.closest("[data-schedule-editor]")?.remove();
        }
    });
}

function filterRules(rules, filters) {
    const query = filters.query.trim().toLowerCase();
    return rules.filter((rule) => {
        if (filters.status === "ENABLED" && !rule.enabled) {
            return false;
        }
        if (filters.status === "DISABLED" && rule.enabled) {
            return false;
        }
        if (!query) {
            return true;
        }
        return `${rule.applicationIdentifier} ${rule.restrictionType}`.toLowerCase().includes(query);
    });
}

function ruleById(id) {
    return currentRules.find((rule) => String(rule.id) === String(id));
}

export async function render({ route }) {
    const filters = {
        query: queryValue("q"),
        status: queryValue("status", "ALL"),
    };
    if (!["ALL", "ENABLED", "DISABLED"].includes(filters.status)) {
        filters.status = "ALL";
    }

    const rules = await api.get("/api/restrictions");
    currentRules = [...rules].sort(
        (a, b) => Number(b.enabled) - Number(a.enabled) || a.applicationIdentifier.localeCompare(b.applicationIdentifier)
    );
    const enabled = rules.filter((rule) => rule.enabled);
    const scheduleCount = rules.reduce((sum, rule) => sum + (rule.schedules?.length || 0), 0);
    const scheduledRules = rules.filter((rule) => rule.restrictionType === "SCHEDULED").length;
    const limitedRules = rules.filter((rule) => rule.restrictionType === "DAILY_LIMIT").length;
    const filtered = filterRules(currentRules, filters);

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Restrictions",
                description: route.description,
                actions: html`
                    <button class="lk-btn lk-btn--primary" type="button" data-new-rule>${icon("plus")} New restriction</button>
                `,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "Rules",
                    icon: "restrictions",
                    value: rules.length,
                    meta: `${scheduledRules} scheduled · ${limitedRules} daily limits`,
                })}
                ${statCard({
                    label: "Enabled",
                    icon: "check",
                    value: enabled.length,
                    meta: `${rules.length - enabled.length} paused`,
                })}
                ${statCard({
                    label: "Time windows",
                    icon: "clock",
                    value: scheduleCount,
                    meta: `Across ${rules.filter((rule) => (rule.schedules?.length || 0) > 0).length} ${pluralize(
                        rules.filter((rule) => (rule.schedules?.length || 0) > 0).length,
                        "rule"
                    )}`,
                })}
                ${statCard({
                    label: "Paused",
                    icon: "pause",
                    value: rules.length - enabled.length,
                    meta: "Kept on record, not currently applied",
                })}
            </div>

            <form class="lk-filter-bar" data-rule-filter>
                ${field({
                    label: "Search",
                    name: "q",
                    type: "search",
                    value: filters.query,
                    placeholder: "Search apps or types…",
                })}
                ${field({
                    label: "Status",
                    name: "status",
                    type: "select",
                    value: filters.status,
                    options: [
                        { value: "ALL", label: "All rules" },
                        { value: "ENABLED", label: "Enabled" },
                        { value: "DISABLED", label: "Paused" },
                    ],
                })}
                <div class="lk-filter-bar__actions">
                    <button class="lk-btn lk-btn--secondary" type="submit">${icon("search")} Filter</button>
                    <button class="lk-btn lk-btn--ghost" type="button" data-clear-rule-filter>Reset</button>
                </div>
            </form>

            ${rules.length === 0
                ? emptyState({
                      icon: "restrictions",
                      title: "No restrictions yet",
                      text: "Define the apps and windows you want the Android client to protect. The web app stores the rules.",
                      action: html`<button class="lk-btn lk-btn--primary lk-btn--sm" type="button" data-new-rule>
                          ${icon("plus")} Create your first restriction
                      </button>`,
                  })
                : filtered.length === 0
                  ? emptyState({
                        icon: "search",
                        title: "No restrictions match these filters",
                        text: "Try a different search term or status.",
                        action: html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-clear-rule-filter>
                            Clear filters
                        </button>`,
                    })
                  : html`<div class="lk-rule-grid">${filtered.map(ruleCard)}</div>`}
        </section>
    `;
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        async (event) => {
            if (event.target.closest("[data-new-rule]")) {
                restrictionForm(null);
                return;
            }

            const editButton = event.target.closest("[data-edit-rule]");
            if (editButton) {
                const rule = ruleById(editButton.getAttribute("data-edit-rule"));
                if (rule) {
                    restrictionForm(rule);
                }
                return;
            }

            const toggleButton = event.target.closest("[data-toggle-rule]");
            if (toggleButton) {
                const rule = ruleById(toggleButton.getAttribute("data-toggle-rule"));
                if (!rule) {
                    return;
                }
                toggleButton.disabled = true;
                try {
                    await api.put(`/api/restrictions/${rule.id}`, { enabled: !rule.enabled });
                    showToast(rule.enabled ? "Restriction paused." : "Restriction enabled.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                    toggleButton.disabled = false;
                }
                return;
            }

            const deleteButton = event.target.closest("[data-delete-rule]");
            if (deleteButton) {
                const rule = ruleById(deleteButton.getAttribute("data-delete-rule"));
                if (!rule) {
                    return;
                }
                const confirmed = await confirmAction({
                    title: `Delete the ${rule.applicationIdentifier} rule?`,
                    message: "This removes the rule and its time windows. The Android client will no longer apply it.",
                    confirmLabel: "Delete restriction",
                });
                if (!confirmed) {
                    return;
                }
                try {
                    await api.delete(`/api/restrictions/${rule.id}`);
                    showToast("Restriction deleted.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                }
                return;
            }

            if (event.target.closest("[data-clear-rule-filter]")) {
                setQuery({ q: null, status: null });
            }
        },
        { signal: controller.signal }
    );

    const filterForm = root.querySelector("[data-rule-filter]");
    filterForm?.addEventListener(
        "submit",
        (event) => {
            event.preventDefault();
            const form = new FormData(filterForm);
            setQuery({
                q: String(form.get("q") || "").trim() || null,
                status: String(form.get("status") || "ALL") === "ALL" ? null : String(form.get("status")),
            });
        },
        { signal: controller.signal }
    );

    if (queryValue("new") === "1") {
        removeQuery("new");
        restrictionForm(null);
    }
}

export function unmount() {
    controller?.abort();
    controller = null;
    currentRules = [];
}
