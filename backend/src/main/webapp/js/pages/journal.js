import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import {
    dateInputValue,
    daysAgo,
    formatDateTime,
    pluralize,
    relativeTime,
    todayInputValue,
} from "../lib/format.js";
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
} from "../ui/page.js";
import { showToast } from "../ui/toast.js";

const pageSize = 8;

let entries = [];
let habits = [];
let habitsById = {};
let controller = null;

function entryCard(entry) {
    const habit = entry.habitId ? habitsById[entry.habitId] : null;
    return html`
        <article class="lk-journal-entry">
            <div class="lk-journal-entry__head">
                <div>
                    <p class="lk-journal-entry__meta">
                        ${badge(formatDateTime(entry.createdAt))}
                        ${habit ? badge(habit.name, "success") : ""}
                        <span class="lk-intensity">${icon("flame")} ${entry.intensity}/10</span>
                    </p>
                    <h2 class="lk-list__title">
                        ${entry.trigger || "A moment worth recording"}
                    </h2>
                </div>
                <div class="lk-cluster">
                    <button
                        class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm"
                        type="button"
                        data-edit-entry="${entry.id}"
                        aria-label="Edit journal entry"
                        title="Edit entry"
                    >
                        ${icon("edit")}
                    </button>
                    <button
                        class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm"
                        type="button"
                        data-delete-entry="${entry.id}"
                        aria-label="Delete journal entry"
                        title="Delete entry"
                    >
                        ${icon("trash")}
                    </button>
                </div>
            </div>
            ${entry.notes
                ? html`<p class="lk-journal-entry__notes">${entry.notes}</p>`
                : html`<p class="lk-text-sm lk-muted">No notes were added.</p>`}
            <div class="lk-journal-entry__meta">
                ${entry.mood ? html`<span class="lk-meta-text">Mood: ${entry.mood}</span>` : ""}
                ${entry.outcome ? html`<span class="lk-meta-text">Outcome: ${entry.outcome}</span>` : ""}
                <span class="lk-text-xs lk-muted">Written ${relativeTime(entry.createdAt)}</span>
            </div>
        </article>
    `;
}

function entryForm(existing) {
    const isEdit = Boolean(existing);
    const habitOptions = [
        {
            value: "",
            label: existing?.habitId ? "Keep current linked habit" : "No linked habit",
        },
        ...habits.map((habit) => ({ value: String(habit.id), label: habit.name })),
    ];
    openDialog({
        title: isEdit ? "Edit journal entry" : "New journal entry",
        description: "Write down what happened without turning it into a verdict.",
        wide: true,
        submitLabel: isEdit ? "Save changes" : "Save entry",
        body: formGrid(html`
            ${field({
                label: "Linked habit",
                name: "habitId",
                type: "select",
                value: existing?.habitId != null ? String(existing.habitId) : "",
                options: habitOptions,
            })}
            ${field({
                label: "Urge intensity",
                name: "intensity",
                type: "number",
                value: String(existing?.intensity ?? 5),
                required: true,
                min: "1",
                max: "10",
                step: "1",
                hint: "1 is barely present; 10 is overwhelming.",
            })}
            ${field({
                label: "Mood",
                name: "mood",
                value: existing?.mood || "",
                placeholder: "Restless",
                max: "50",
            })}
            ${field({
                label: "Trigger",
                name: "trigger",
                value: existing?.trigger || "",
                placeholder: "The moment before the urge",
                max: "100",
            })}
            ${field({
                label: "Outcome",
                name: "outcome",
                value: existing?.outcome || "",
                placeholder: "What you did next",
                max: "50",
            })}
            <div class="lk-form-grid__full">
                ${field({
                    label: "Notes",
                    name: "notes",
                    type: "textarea",
                    value: existing?.notes || "",
                    rows: 6,
                    placeholder: "What happened, what you noticed, and what you want to remember.",
                })}
            </div>
            <div class="lk-form-grid__full">
                <p class="lk-form-note">
                    Entries are dated when they are saved. Use the notes to capture any timing that matters.
                </p>
            </div>
        `),
        onSubmit: async (form) => {
            const habitId = String(form.get("habitId") || "");
            const payload = {
                habitId: habitId ? Number(habitId) : null,
                intensity: Number(form.get("intensity") || 0),
                mood: String(form.get("mood") || "").trim(),
                trigger: String(form.get("trigger") || "").trim(),
                outcome: String(form.get("outcome") || "").trim(),
                notes: String(form.get("notes") || "").trim(),
            };
            if (isEdit) {
                await api.put(`/api/journal/${existing.id}`, payload);
                showToast("Journal entry updated.");
            } else {
                await api.post("/api/journal", payload);
                showToast("Journal entry saved.");
            }
            refreshView();
        },
    });
}

function entryById(id) {
    return entries.find((entry) => String(entry.id) === String(id));
}

function pagination(page, total, size) {
    const totalPages = Math.max(1, Math.ceil(total / size));
    return html`
        <div class="lk-pagination">
            <span class="lk-page-numbers">Page ${page} of ${totalPages} · ${total} ${pluralize(total, "entry", "entries")}</span>
            <div class="lk-cluster">
                <button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-journal-page="${page - 1}" ${page <= 1 ? "disabled" : ""}>
                    Previous
                </button>
                <button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-journal-page="${page + 1}" ${page >= totalPages ? "disabled" : ""}>
                    Next
                </button>
            </div>
        </div>
    `;
}

export async function render({ route }) {
    const today = todayInputValue();
    const habitId = queryValue("habitId");
    const from = queryValue("from");
    const to = queryValue("to");
    const page = Math.max(1, Number(queryValue("page", "1")) || 1);

    const [entriesPage, habitsList, allEntries, thisWeek] = await Promise.all([
        api.get("/api/journal", {
            query: { habitId, from, to, page, size: pageSize },
        }),
        api.get("/api/habits"),
        api.get("/api/journal", { query: { page: 1, size: 1 } }),
        api.get("/api/journal", {
            query: { from: dateInputValue(daysAgo(6)), to: today, page: 1, size: 1 },
        }),
    ]);

    entries = entriesPage.items || [];
    habits = habitsList;
    habitsById = Object.fromEntries(habits.map((habit) => [habit.id, habit]));

    const filtered = Boolean(habitId || from || to);
    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Journal",
                description: route.description,
                actions: html`
                    <button class="lk-btn lk-btn--primary" type="button" data-new-entry>${icon("plus")} New entry</button>
                `,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "All entries",
                    icon: "journal",
                    value: allEntries.total || 0,
                    meta: "A private record of the work",
                })}
                ${statCard({
                    label: "This week",
                    icon: "calendar",
                    value: thisWeek.total || 0,
                    meta: "Entries saved in the last 7 days",
                })}
                ${statCard({
                    label: "Linked habits",
                    icon: "habits",
                    value: habits.length,
                    meta: "Habits available for context",
                })}
                ${statCard({
                    label: "Entries in view",
                    icon: "search",
                    value: entriesPage.total || 0,
                    meta: filtered ? "Matching the current filters" : "All time",
                })}
            </div>

            <form class="lk-filter-bar" data-journal-filter>
                ${field({
                    label: "Habit",
                    name: "habitId",
                    type: "select",
                    value: habitId,
                    options: [
                        { value: "", label: "All habits" },
                        ...habits.map((habit) => ({ value: String(habit.id), label: habit.name })),
                    ],
                })}
                ${field({
                    label: "From",
                    name: "from",
                    type: "date",
                    value: from,
                    max: to || today,
                })}
                ${field({
                    label: "To",
                    name: "to",
                    type: "date",
                    value: to,
                    min: from,
                    max: today,
                })}
                <div class="lk-filter-bar__actions">
                    <button class="lk-btn lk-btn--secondary" type="submit">${icon("search")} Filter</button>
                    <button class="lk-btn lk-btn--ghost" type="button" data-clear-journal-filter>Reset</button>
                </div>
            </form>

            ${entries.length === 0
                ? emptyState({
                      icon: "journal",
                      title: filtered ? "No entries match these filters" : "The page is still blank",
                      text: filtered
                          ? "Try a wider date range or clear the habit filter."
                          : "Record what happened, what triggered it, and what you want to remember. No one else can read it.",
                      action: filtered
                          ? html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-clear-journal-filter>
                                Clear filters
                            </button>`
                          : html`<button class="lk-btn lk-btn--primary lk-btn--sm" type="button" data-new-entry>
                                ${icon("plus")} Write the first entry
                            </button>`,
                  })
                : html`
                      <div class="lk-journal-list">${entries.map(entryCard)}</div>
                      ${pagination(entriesPage.page, entriesPage.total, entriesPage.size)}
                  `}
        </section>
    `;
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        async (event) => {
            if (event.target.closest("[data-new-entry]")) {
                entryForm(null);
                return;
            }

            const editButton = event.target.closest("[data-edit-entry]");
            if (editButton) {
                const entry = entryById(editButton.getAttribute("data-edit-entry"));
                if (entry) {
                    entryForm(entry);
                }
                return;
            }

            const deleteButton = event.target.closest("[data-delete-entry]");
            if (deleteButton) {
                const entry = entryById(deleteButton.getAttribute("data-delete-entry"));
                if (!entry) {
                    return;
                }
                const confirmed = await confirmAction({
                    title: "Delete this journal entry?",
                    message: "This permanently removes the entry. Nothing else in your workspace is affected.",
                    confirmLabel: "Delete entry",
                });
                if (!confirmed) {
                    return;
                }
                try {
                    await api.delete(`/api/journal/${entry.id}`);
                    showToast("Journal entry deleted.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                }
                return;
            }

            const pageButton = event.target.closest("[data-journal-page]");
            if (pageButton) {
                const nextPage = Math.max(1, Number(pageButton.getAttribute("data-journal-page")) || 1);
                setQuery({ page: nextPage === 1 ? null : nextPage });
                return;
            }

            if (event.target.closest("[data-clear-journal-filter]")) {
                setQuery({ habitId: null, from: null, to: null, page: null });
            }
        },
        { signal: controller.signal }
    );

    const filterForm = root.querySelector("[data-journal-filter]");
    filterForm?.addEventListener(
        "submit",
        (event) => {
            event.preventDefault();
            const form = new FormData(filterForm);
            const from = String(form.get("from") || "");
            const to = String(form.get("to") || "");
            if (from && to && from > to) {
                showToast("The start date must be before the end date.", { variant: "danger" });
                return;
            }
            setQuery({
                habitId: String(form.get("habitId") || "") || null,
                from: from || null,
                to: to || null,
                page: null,
            });
        },
        { signal: controller.signal }
    );

    if (queryValue("new") === "1") {
        removeQuery("new");
        entryForm(null);
    }
}

export function unmount() {
    controller?.abort();
    controller = null;
    entries = [];
    habits = [];
    habitsById = {};
}
