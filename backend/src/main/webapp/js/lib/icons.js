import { raw } from "./dom.js";

const iconNamePattern = /^[a-z0-9-]+$/;

export function icon(name, className = "") {
    if (!iconNamePattern.test(name)) {
        return raw("");
    }

    const safeClass = String(className).replace(/[^\w\s-]/g, "").trim();
    const classes = `lk-icon${safeClass ? ` ${safeClass}` : ""}`;
    return raw(
        `<svg class="${classes}" aria-hidden="true" focusable="false"><use href="#i-${name}"></use></svg>`
    );
}
