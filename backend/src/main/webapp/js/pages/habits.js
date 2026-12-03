import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import {
    dateInputValue,
    daysAgo,
    formatDate,
    formatNumber,
    formatPercent,
    pluralize,
    titleCase,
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
    statusBadge,
} from "../ui/page.js";
import { showToast } from "../ui/toast.js";

const habitTypes = ["BUILD", "REDUCE", "QUIT"];
const habitStatuses = ["ACTIVE", "PAUSED", "COMPLETED", "ARCHIVED"];
const logStatuses = ["COMPLETED", "PARTIAL", "FAILED", "SKIPPED"];

const typeDescriptions = {
    BUILD: "Repeat a behavior you want to strengthen.",
    REDUCE: "Create a healthy boundary around something you want less of.",
    QUIT: "Step away from a behavior that no longer serves you.",
};

let currentHabits = [];
let statisticsById = {};
let controller = null;

function targetLabel(habit) {
    if (habit.targetValue == null) {
        return "No numeric target";
    }
    const amount = formatNumber(habit.targetValue, { maximumFractionDigits: 2 });
    return `${amount}${habit.targetUnit ? ` ${habit.targetUnit}` : ""}`;
}

function habitDescription(habit) {
    return habit.description || typeDescriptions[habit.habitType] || typeDescriptions.BUILD;
}

function statusOptions() {
    return habitStatuses.map((status) => ({ value: status, label: titleCase(status) }));
}

function categoryOptions(selected) {
    const categories = [...new Set(currentHabits.map((habit) => habit.category).filter(Boolean))].sort((a, b) =>
        a.localeCompare(b)
    );
    return [
        { value: "", label: "All categories" },
        ...categories.map((category) => ({
            value: category,
            label: category,
            selected: category === selected,
        })),
    ];
}

function filterHabits(habits, filters) {
    const query = filters.query.trim().toLowerCase();
    return habits.filter((habit) => {
        if (filters.status !== "ALL" && habit.status !== filters.status) {
            return false;
        }
        if (filters.category && habit.category !== filters.category) {
            return false;
        }
        if (!query) {
            return true;
        }
        return [habit.name, habit.description, habit.category, habit.targetUnit]
            .filter(Boolean)
            .some((value) => value.toLowerCase().includes(query));
    });
}

function sortHabits(habits) {
    const order = { ACTIVE: 0, PAUSED: 1, COMPLETED: 2, ARCHIVED: 3 };
    return [...habits].sort((a, b) => {
        const statusDelta = (order[a.status] ?? 9) - (order[b.status] ?? 9);
        return statusDelta || a.name.localeCompare(b.name);
    });
}

function habitCard(habit) {
    const stats = statisticsById[habit.id] || {};
    const canLog = habit.status === "ACTIVE" || habit.status === "PAUSED";
    return html`
        <article class="lk-habit-card">
            <div class="lk-habit-card__head">
                <div>
                    <h2 class="lk-habit-card__title">${habit.name}</h2>
                    <p class="lk-habit-card__description">${habitDescription(habit)}</p>
                </div>
                ${statusBadge(habit.status)}
            </div>
            <div class="lk-habit-card__body">
                <div class="lk-habit-meta">
                    ${statusBadge(habit.habitType)}
                    ${habit.category ? badge(habit.category) : ""}
                    ${habit.targetFrequency ? statusBadge(habit.targetFrequency) : ""}
                </div>
                <div class="lk-spread">
                    <span class="lk-meta-text">${targetLabel(habit)}</span>
                    <span class="lk-meta-text">${icon("flame")} ${stats.currentStreak || 0} day streak</span>
                </div>
                <div class="lk-spread">
                    <span class="lk-text-xs lk-muted">Started ${formatDate(habit.startDate)}</span>
                    <span class="lk-text-xs ${habit.completed ? "lk-text-success" : "lk-muted"}">
                        ${habit.completed ? "Logged today" : "Not logged today"}
                    </span>
                </div>
            </div>
            <div class="lk-habit-card__foot">
                <div class="lk-cluster">
                    ${canLog
                        ? html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-log-habit="${habit.id}">
                              ${icon("check")} Log
                          </button>`
                        : ""}
                    <button class="lk-btn lk-btn--quiet lk-btn--sm" type="button" data-history-habit="${habit.id}">
                        History
                    </button>
                </div>
                <div class="lk-cluster">
                    <button
                        class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm"
                        type="button"
                        data-edit-habit="${habit.id}"
                        aria-label="Edit ${habit.name}"
                        title="Edit habit"
                    >
                        ${icon("edit")}
                    </button>
                    <button
                        class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm"
                        type="button"
                        data-delete-habit="${habit.id}"
                        aria-label="Delete ${habit.name}"
                        title="Delete habit"
                    >
                        ${icon("trash")}
                    </button>
                </div>
            </div>
        </article>
    `;
}

function habitForm(existing) {
    const isEdit = Boolean(existing);
    const dialog = openDialog({
        title: isEdit ? "Edit habit" : "Create a habit",
        description: isEdit
            ? "Adjust the practice without losing its history."
            : "Choose something small enough to repeat and clear enough to recognize.",
        wide: true,
        submitLabel: isEdit ? "Save changes" : "Create habit",
        body: formGrid(html`
            ${field({
                label: "Habit name",
                name: "name",
                value: existing?.name || "",
                required: true,
                placeholder: "Read before bed",
                max: "100",
            })}
            ${field({
                label: "Category",
                name: "category",
                value: existing?.category || "",
                placeholder: "Health",
                max: "50",
            })}
            <div class="lk-form-grid__full">
                ${field({
                    label: "Description",
                    name: "description",
                    type: "textarea",
                    value: existing?.description || "",
                    placeholder: "Why this matters, or what a good version looks like.",
                    rows: 3,
                })}
            </div>
            ${field({
                label: "Habit type",
                name: "habitType",
                type: "select",
                value: existing?.habitType || "BUILD",
                options: habitTypes.map((type) => ({ value: type, label: titleCase(type) })),
            })}
            ${field({
                label: "Target frequency",
                name: "targetFrequency",
                type: "select",
                value: existing?.targetFrequency || "DAILY",
                options: ["DAILY", "WEEKLY", "MONTHLY"].map((frequency) => ({
                    value: frequency,
                    label: titleCase(frequency),
                })),
            })}
            ${field({
                label: "Target value",
                name: "targetValue",
                type: "number",
                value: existing?.targetValue != null ? String(existing.targetValue) : "",
                min: "0",
                step: "any",
                placeholder: "8",
                hint: "Optional. Leave blank for a yes-or-no habit.",
            })}
            ${field({
                label: "Target unit",
                name: "targetUnit",
                value: existing?.targetUnit || "",
                placeholder: "glasses",
                max: "30",
            })}
            ${field({
                label: "Start date",
                name: "startDate",
                type: "date",
                value: existing?.startDate ? dateInputValue(existing.startDate) : todayInputValue(),
            })}
            ${field({
                label: "Status",
                name: "status",
                type: "select",
                value: existing?.status || "ACTIVE",
                options: statusOptions(),
            })}
            <div class="lk-form-grid__full">
                <p class="lk-form-note">
                    A completed or partial log on today's date marks the habit as logged for today.
                </p>
            </div>
        `),
        onSubmit: async (form) => {
            const targetValue = String(form.get("targetValue") || "").trim();
            const payload = {
                name: String(form.get("name") || "").trim(),
                description: String(form.get("description") || "").trim(),
                category: String(form.get("category") || "").trim(),
                habitType: String(form.get("habitType") || "BUILD"),
                targetValue: targetValue ? Number(targetValue) : null,
                targetUnit: String(form.get("targetUnit") || "").trim(),
                targetFrequency: String(form.get("targetFrequency") || "DAILY"),
                startDate: String(form.get("startDate") || todayInputValue()),
                status: String(form.get("status") || "ACTIVE"),
            };
            if (isEdit) {
                await api.put(`/api/habits/${existing.id}`, payload);
                showToast("Habit updated.");
            } else {
                await api.post("/api/habits", payload);
                showToast("Habit created.");
            }
            refreshView();
        },
    });
    return dialog;
}

function logForm(habit) {
    openDialog({
        title: `Log ${habit.name}`,
        description: "Record what actually happened. The history is more useful than a perfect record.",
        submitLabel: "Save log",
        body: formGrid(html`
            ${field({
                label: "Date",
                name: "logDate",
                type: "date",
                value: todayInputValue(),
                max: todayInputValue(),
                required: true,
            })}
            ${field({
                label: "Status",
                name: "status",
                type: "select",
                value: "COMPLETED",
                options: logStatuses.map((status) => ({ value: status, label: titleCase(status) })),
            })}
            ${field({
                label: "Quantity",
                name: "quantity",
                type: "number",
                min: "0",
                step: "any",
                placeholder: targetLabel(habit),
            })}
            ${field({
                label: "Notes",
                name: "notes",
                type: "textarea",
                rows: 3,
                placeholder: "What helped, or what got in the way?",
            })}
        `),
        onSubmit: async (form) => {
            const quantity = String(form.get("quantity") || "").trim();
            await api.post(`/api/habits/${habit.id}/logs`, {
                logDate: String(form.get("logDate")),
                status: String(form.get("status")),
                quantity: quantity ? Number(quantity) : null,
                notes: String(form.get("notes") || "").trim(),
            });
            showToast("Habit log saved.");
            refreshView();
        },
    });
}

function logRow(log) {
    const iconName =
        log.status === "COMPLETED" ? "check" : log.status === "PARTIAL" ? "clock" : log.status === "FAILED" ? "x" : "pause";
    return html`
        <div class="lk-list__item">
            <span class="lk-icon-box">${icon(iconName)}</span>
            <div class="lk-list__main">
                <p class="lk-list__title">${formatDate(log.logDate, { weekday: "short", month: "short", day: "numeric" })}</p>
                <p class="lk-list__sub">
                    ${log.quantity != null ? `${formatNumber(log.quantity, { maximumFractionDigits: 2 })} recorded` : "No quantity"}
                    ${log.notes ? ` · ${log.notes}` : ""}
                </p>
            </div>
            ${statusBadge(log.status)}
        </div>
    `;
}

async function historyDialog(habit) {
    const stats = statisticsById[habit.id] || {};
    const dialog = openDialog({
        title: `${habit.name} history`,
        description: "All-time statistics, plus logs from the last 30 days.",
        wide: true,
        submitLabel: null,
        cancelLabel: "Close",
        body: html`<div data-dialog-history><p class="lk-text-sm lk-muted">Loading history…</p></div>`,
    });

    const target = dialog.querySelector("[data-dialog-history]");
    try {
        const logs = await api.get(`/api/habits/${habit.id}/logs`, {
            query: { from: dateInputValue(daysAgo(29)), to: todayInputValue() },
        });
        const sorted = [...logs].sort((a, b) => String(b.logDate).localeCompare(String(a.logDate)));
        target.innerHTML = html`
            <div class="lk-history-stats">
                <div class="lk-history-stat">
                    <p class="lk-history-stat__label">Total logs</p>
                    <p class="lk-history-stat__value">${stats.totalLogs || 0}</p>
                </div>
                <div class="lk-history-stat">
                    <p class="lk-history-stat__label">Completion</p>
                    <p class="lk-history-stat__value">${formatPercent(stats.completionRate || 0)}</p>
                </div>
                <div class="lk-history-stat">
                    <p class="lk-history-stat__label">Current streak</p>
                    <p class="lk-history-stat__value">${stats.currentStreak || 0}d</p>
                </div>
                <div class="lk-history-stat">
                    <p class="lk-history-stat__label">Longest streak</p>
                    <p class="lk-history-stat__value">${stats.longestStreak || 0}d</p>
                </div>
            </div>
            <div class="lk-spread lk-margin-bottom">
                <span class="lk-text-xs lk-muted">Last 30 days</span>
                <span class="lk-text-xs lk-muted">${pluralize(sorted.length, "log")}</span>
            </div>
            ${sorted.length
                ? html`<div class="lk-list">${sorted.map(logRow)}</div>`
                : emptyState({
                      icon: "habits",
                      title: "No logs in this window",
                      text: "Use the Log button on the habit card to record today's practice.",
                  })}
        `.value;
    } catch (error) {
        target.innerHTML = html`<p class="lk-form-error" style="margin: 0">${error.message}</p>`.value;
    }
}

export async function render({ route }) {
    const filters = {
        query: queryValue("q"),
        status: queryValue("status", "ALL"),
        category: queryValue("category"),
    };
    if (!habitStatuses.includes(filters.status)) {
        filters.status = "ALL";
    }

    const habits = sortHabits(await api.get("/api/habits"));
    const statistics = await Promise.all(
        habits.map((habit) => api.get(`/api/habits/${habit.id}/statistics`))
    );
    statisticsById = Object.fromEntries(statistics.map((entry) => [entry.habitId, entry]));
    currentHabits = habits;

    const filtered = filterHabits(habits, filters);
    const active = habits.filter((habit) => habit.status === "ACTIVE");
    const loggedToday = habits.filter((habit) => habit.completed && habit.status !== "ARCHIVED");
    const archived = habits.filter((habit) => habit.status === "ARCHIVED").length;
    const bestStreak = statistics.reduce((best, entry) => Math.max(best, entry.currentStreak || 0), 0);

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Habits",
                description: route.description,
                actions: html`
                    <button class="lk-btn lk-btn--primary" type="button" data-new-habit>${icon("plus")} New habit</button>
                `,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "Active habits",
                    icon: "habits",
                    value: active.length,
                    meta: `${habits.length} total · ${archived} archived`,
                })}
                ${statCard({
                    label: "Logged today",
                    icon: "check",
                    value: loggedToday.length,
                    meta: active.length ? `${formatPercent((loggedToday.length / active.length) * 100)} of active habits` : "No active habits",
                })}
                ${statCard({
                    label: "Best current streak",
                    icon: "flame",
                    value: `${bestStreak}d`,
                    meta: bestStreak === 1 ? "One day at a time" : "Keep the chain intact",
                })}
                ${statCard({
                    label: "Archived",
                    icon: "clock",
                    value: archived,
                    meta: "Out of the way, still on record",
                })}
            </div>

            <form class="lk-filter-bar" data-habit-filter>
                ${field({
                    label: "Search",
                    name: "q",
                    type: "search",
                    value: filters.query,
                    placeholder: "Search habits…",
                })}
                ${field({
                    label: "Status",
                    name: "status",
                    type: "select",
                    value: filters.status,
                    options: [
                        { value: "ALL", label: "All statuses" },
                        ...habitStatuses.map((status) => ({ value: status, label: titleCase(status) })),
                    ],
                })}
                ${field({
                    label: "Category",
                    name: "category",
                    type: "select",
                    value: filters.category,
                    options: categoryOptions(filters.category),
                })}
                <div class="lk-filter-bar__actions">
                    <button class="lk-btn lk-btn--secondary" type="submit">${icon("search")} Filter</button>
                    <button class="lk-btn lk-btn--ghost" type="button" data-clear-habit-filter>Reset</button>
                </div>
            </form>

            ${habits.length === 0
                ? emptyState({
                      icon: "habits",
                      title: "No habits yet",
                      text: "Create the first practice you want to keep. Start small enough that today is realistic.",
                      action: html`<button class="lk-btn lk-btn--primary lk-btn--sm" type="button" data-new-habit>
                          ${icon("plus")} Create your first habit
                      </button>`,
                  })
                : filtered.length === 0
                  ? emptyState({
                        icon: "search",
                        title: "No habits match these filters",
                        text: "Try a different status, category, or search term.",
                        action: html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-clear-habit-filter>
                            Clear filters
                        </button>`,
                    })
                  : html`<div class="lk-habit-grid">${filtered.map(habitCard)}</div>`}
        </section>
    `;
}

function habitById(id) {
    return currentHabits.find((habit) => String(habit.id) === String(id));
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        async (event) => {
            if (event.target.closest("[data-new-habit]")) {
                habitForm(null);
                return;
            }

            const editButton = event.target.closest("[data-edit-habit]");
            if (editButton) {
                const habit = habitById(editButton.getAttribute("data-edit-habit"));
                if (habit) {
                    habitForm(habit);
                }
                return;
            }

            const logButton = event.target.closest("[data-log-habit]");
            if (logButton) {
                const habit = habitById(logButton.getAttribute("data-log-habit"));
                if (habit) {
                    logForm(habit);
                }
                return;
            }

            const historyButton = event.target.closest("[data-history-habit]");
            if (historyButton) {
                const habit = habitById(historyButton.getAttribute("data-history-habit"));
                if (habit) {
                    await historyDialog(habit);
                }
                return;
            }

            const deleteButton = event.target.closest("[data-delete-habit]");
            if (deleteButton) {
                const habit = habitById(deleteButton.getAttribute("data-delete-habit"));
                if (!habit) {
                    return;
                }
                const confirmed = await confirmAction({
                    title: `Delete ${habit.name}?`,
                    message: "This removes the habit and all of its recorded logs. This cannot be undone.",
                    confirmLabel: "Delete habit",
                });
                if (!confirmed) {
                    return;
                }
                try {
                    await api.delete(`/api/habits/${habit.id}`);
                    showToast("Habit deleted.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                }
                return;
            }

            if (event.target.closest("[data-clear-habit-filter]")) {
                setQuery({ q: null, status: null, category: null });
            }
        },
        { signal: controller.signal }
    );

    const filterForm = root.querySelector("[data-habit-filter]");
    filterForm?.addEventListener(
        "submit",
        (event) => {
            event.preventDefault();
            const form = new FormData(filterForm);
            setQuery({
                q: String(form.get("q") || "").trim() || null,
                status: String(form.get("status") || "ALL") === "ALL" ? null : String(form.get("status")),
                category: String(form.get("category") || "") || null,
            });
        },
        { signal: controller.signal }
    );

    if (queryValue("new") === "1") {
        removeQuery("new");
        habitForm(null);
    }
}

export function unmount() {
    controller?.abort();
    controller = null;
    currentHabits = [];
    statisticsById = {};
}
