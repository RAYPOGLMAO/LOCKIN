export const $ = (selector, root = document) => root.querySelector(selector);
export const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

export function escapeHtml(value) {
    return String(value)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

export class SafeHtml {
    constructor(value) {
        this.value = value;
    }

    toString() {
        return this.value;
    }
}

export const raw = (value) => new SafeHtml(String(value));

function renderValue(value) {
    if (value == null || value === false) {
        return "";
    }
    if (value instanceof SafeHtml) {
        return value.value;
    }
    if (Array.isArray(value)) {
        return value.map(renderValue).join("");
    }
    return escapeHtml(value);
}

export function html(strings, ...values) {
    return new SafeHtml(
        strings.reduce((output, string, index) => {
            return output + string + (index < values.length ? renderValue(values[index]) : "");
        }, "")
    );
}

export function setHtml(element, content) {
    if (!element) {
        return;
    }
    element.innerHTML = content instanceof SafeHtml ? content.value : escapeHtml(content);
}

export function on(target, type, listener, options) {
    target.addEventListener(type, listener, options);
    return () => target.removeEventListener(type, listener, options);
}

export function delegate(root, type, selector, listener) {
    return on(root, type, (event) => {
        const match = event.target.closest(selector);
        if (match && root.contains(match)) {
            listener(event, match);
        }
    });
}

export function focusableElements(root) {
    return $$(
        'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
        root
    ).filter((element) => !element.hidden && element.getClientRects().length > 0);
}
