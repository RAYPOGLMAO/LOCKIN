import { html, raw } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import { titleCase } from "../lib/format.js";

const badgeVariants = {
    ACTIVE: "success",
    COMPLETED: "success",
    SENT: "success",
    BUILD: "success",
    REDUCE: "accent",
    QUIT: "danger",
    FAILED: "danger",
    CANCELLED: "danger",
    SKIPPED: "info",
    PARTIAL: "gold",
    PAUSED: "info",
    ARCHIVED: "info",
    PENDING: "gold",
    SCHEDULED: "gold",
    DAILY_LIMIT: "info",
    FOCUS: "success",
    STRICT: "accent",
    DAILY: "success",
    WEEKLY: "info",
    MONTHLY: "accent",
};

export function badge(label, variant = "") {
    return html`<span class="lk-badge ${variant ? raw(`lk-badge--${variant}`) : ""}">${label}</span>`;
}

export function statusBadge(status) {
    if (!status) {
        return badge("Unknown", "info");
    }
    return badge(titleCase(status), badgeVariants[status] || "");
}

export function pageHead({ kicker, title, description, actions = null }) {
    return html`
        <div class="lk-page-head">
            <div class="lk-page-head__copy">
                <p class="lk-page-head__kicker">${kicker}</p>
                <h1 class="lk-page-head__title" id="page-title">${title}</h1>
                ${description ? html`<p class="lk-page-head__description">${description}</p>` : ""}
            </div>
            ${actions ? html`<div class="lk-page-head__actions">${actions}</div>` : ""}
        </div>
    `;
}

export function sectionHead({ title, meta = "", actions = null }) {
    return html`
        <div class="lk-section__head">
            <h2 class="lk-section__title">${title}</h2>
            <div class="lk-cluster">
                ${meta ? html`<span class="lk-section__meta">${meta}</span>` : ""}
                ${actions}
            </div>
        </div>
    `;
}

export function statCard({ label, icon: iconName, value, meta = "" }) {
    return html`
        <article class="lk-stat">
            <p class="lk-stat__label">${icon(iconName)}<span>${label}</span></p>
            <p class="lk-stat__value">${value}</p>
            ${meta ? html`<p class="lk-stat__meta">${meta}</p>` : ""}
        </article>
    `;
}

export function emptyState({ icon: iconName = "info", title, text, action = null }) {
    return html`
        <div class="lk-empty">
            <span class="lk-empty__icon">${icon(iconName)}</span>
            <p class="lk-empty__title">${title}</p>
            <p class="lk-empty__text">${text}</p>
            ${action ? html`<div class="lk-empty__action">${action}</div>` : ""}
        </div>
    `;
}

export function loadingPage(route) {
    return html`
        <section class="lk-page" aria-labelledby="page-title" aria-busy="true">
            <div class="lk-page-head">
                <div class="lk-page-head__copy">
                    <p class="lk-page-head__kicker">${route?.kicker || "Workspace"}</p>
                    <h1 class="lk-page-head__title" id="page-title">${route?.title || "Loading"}</h1>
                    <p class="lk-page-head__description">${route?.description || ""}</p>
                </div>
            </div>
            <div class="lk-page-loading">
                <div class="lk-page-loading__head">
                    <span class="lk-skeleton" style="height: 18px; width: 46%"></span>
                    <span class="lk-skeleton" style="height: 12px; width: 72%"></span>
                </div>
                <div class="lk-page-loading__grid">
                    ${Array.from({ length: 4 }, () => html`<span class="lk-skeleton" style="height: 112px"></span>`)}
                </div>
                <span class="lk-skeleton" style="height: 280px"></span>
            </div>
        </section>
    `;
}

export function field({
    label,
    name,
    type = "text",
    value = "",
    required = false,
    placeholder = "",
    hint = "",
    options = [],
    rows = 4,
    min,
    max,
    step,
    autocomplete = "",
    disabled = false,
}) {
    const labelMarkup = html`<span class="lk-field__label">${label}${required ? html`<span aria-hidden="true"> *</span>` : ""}</span>`;
    const optionalAttributes = [
        required ? "required" : "",
        placeholder ? `placeholder="${String(placeholder).replace(/&/g, "&amp;").replace(/"/g, "&quot;").replace(/</g, "&lt;")}"` : "",
        min !== undefined && min !== null ? `min="${String(min)}"` : "",
        max !== undefined && max !== null ? `max="${String(max)}"` : "",
        step !== undefined && step !== null ? `step="${String(step)}"` : "",
        autocomplete ? `autocomplete="${String(autocomplete)}"` : "",
        disabled ? "disabled" : "",
    ]
        .filter(Boolean)
        .join(" ");

    let control;
    if (type === "select") {
        control = html`<select class="lk-select" name="${name}" ${raw(optionalAttributes)}>
            ${options.map(
                (option) => html`<option value="${option.value}" ${option.value === value ? raw("selected") : ""}>
                    ${option.label}
                </option>`
            )}
        </select>`;
    } else if (type === "textarea") {
        control = html`<textarea class="lk-textarea" name="${name}" rows="${rows}" ${raw(optionalAttributes)}>${value}</textarea>`;
    } else {
        control = html`<input class="lk-input" type="${type}" name="${name}" value="${value}" ${raw(optionalAttributes)}>`;
    }

    return html`
        <label class="lk-field">
            ${labelMarkup}
            ${control}
            ${hint ? html`<span class="lk-field__hint">${hint}</span>` : ""}
        </label>
    `;
}

export function switchField({ label, name, checked = false, hint = "" }) {
    return html`
        <label class="lk-switch-row">
            <span class="lk-switch">
                <input type="checkbox" name="${name}" ${checked ? raw("checked") : ""}>
                <span class="lk-switch__track" aria-hidden="true"></span>
            </span>
            <span>
                <span class="lk-switch-row__label">${label}</span>
                ${hint ? html`<span class="lk-field__hint">${hint}</span>` : ""}
            </span>
        </label>
    `;
}

export function formGrid(content, columns = 2) {
    return html`<div class="lk-form-grid ${columns === 1 ? "lk-form-grid--1" : ""}">${content}</div>`;
}

export function refreshView() {
    document.dispatchEvent(new CustomEvent("lockin:refresh"));
}

export function setQuery(params, { push = true } = {}) {
    const url = new URL(window.location.href);
    Object.entries(params).forEach(([key, value]) => {
        if (value === undefined || value === null || value === "") {
            url.searchParams.delete(key);
        } else {
            url.searchParams.set(key, String(value));
        }
    });
    const method = push ? "pushState" : "replaceState";
    window.history[method]({}, "", url);
    refreshView();
}

export function removeQuery(...keys) {
    const url = new URL(window.location.href);
    keys.forEach((key) => url.searchParams.delete(key));
    window.history.replaceState({}, "", url);
}

export function queryValue(name, fallback = "") {
    return new URL(window.location.href).searchParams.get(name) ?? fallback;
}
