import { html, raw } from "../lib/dom.js";
import { icon } from "../lib/icons.js";

export function openDialog({
    title,
    description = "",
    body,
    submitLabel = "Save",
    cancelLabel = "Cancel",
    onSubmit = null,
    wide = false,
    danger = false,
}) {
    const dialog = document.createElement("dialog");
    dialog.className = `lk-dialog${wide ? " lk-dialog--wide" : ""}`;
    dialog.innerHTML = html`
        <div class="lk-dialog__head">
            <div>
                <h2 class="lk-dialog__title">${title}</h2>
                ${description ? html`<p class="lk-dialog__description">${description}</p>` : ""}
            </div>
            <button class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm" type="button" data-dialog-close aria-label="Close dialog">
                ${icon("x")}
            </button>
        </div>
        <form class="lk-dialog__form" data-dialog-form novalidate>
            <div class="lk-dialog__body">${body}</div>
            <p class="lk-form-error" data-dialog-error role="alert" hidden></p>
            <div class="lk-dialog__foot">
                <button class="lk-btn lk-btn--ghost" type="button" data-dialog-close>${cancelLabel}</button>
                ${submitLabel
                    ? html`<button class="lk-btn ${danger ? "lk-btn--danger" : "lk-btn--primary"}" type="submit" data-dialog-submit>
                          ${submitLabel}
                      </button>`
                    : ""}
            </div>
        </form>
    `.value;

    const form = dialog.querySelector("[data-dialog-form]");
    const errorBox = dialog.querySelector("[data-dialog-error]");
    const submitButton = dialog.querySelector("[data-dialog-submit]");
    const closeButtons = dialog.querySelectorAll("[data-dialog-close]");

    let busy = false;

    function close() {
        if (dialog.open) {
            dialog.close();
        }
    }

    function setBusy(value) {
        busy = value;
        if (submitButton) {
            submitButton.disabled = value;
            submitButton.setAttribute("aria-busy", String(value));
        }
        closeButtons.forEach((button) => {
            button.disabled = value;
        });
    }

    closeButtons.forEach((button) => button.addEventListener("click", close));

    form.addEventListener("submit", async (event) => {
        event.preventDefault();
        if (busy || !form.reportValidity()) {
            return;
        }
        if (!onSubmit) {
            close();
            return;
        }

        errorBox.hidden = true;
        setBusy(true);
        try {
            const result = await onSubmit(new FormData(form), dialog);
            if (result !== false && dialog.open) {
                close();
            }
        } catch (error) {
            errorBox.textContent = error?.message || "Something went wrong. Please try again.";
            errorBox.hidden = false;
        } finally {
            if (dialog.open) {
                setBusy(false);
            }
        }
    });

    const handleNavigate = () => close();
    document.addEventListener("lockin:navigate", handleNavigate, { once: true });
    dialog.addEventListener(
        "close",
        () => {
            document.removeEventListener("lockin:navigate", handleNavigate);
            dialog.remove();
        },
        { once: true }
    );

    document.body.append(dialog);
    dialog.showModal();
    window.requestAnimationFrame(() => {
        const first = dialog.querySelector("input, select, textarea");
        if (first && !first.disabled) {
            first.focus();
        } else {
            submitButton?.focus();
        }
    });

    return dialog;
}

export function confirmAction({
    title,
    message,
    confirmLabel = "Delete",
    cancelLabel = "Cancel",
    danger = true,
}) {
    return new Promise((resolve) => {
        let settled = false;
        const dialog = openDialog({
            title,
            body: html`<p class="lk-confirm-text">${message}</p>`,
            submitLabel: confirmLabel,
            cancelLabel,
            danger,
            onSubmit: () => {
                settled = true;
                resolve(true);
            },
        });
        dialog.addEventListener(
            "close",
            () => {
                if (!settled) {
                    resolve(false);
                }
            },
            { once: true }
        );
    });
}

export function dialogButtonAttributes() {
    return raw("");
}
