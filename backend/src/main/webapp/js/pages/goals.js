import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import {
    dateInputValue,
    formatDate,
    formatPercent,
    pluralize,
    titleCase,
    toDate,
    todayInputValue,
} from "../lib/format.js";
import { confirmAction, openDialog } from "../ui/dialog.js";
import {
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

const goalStatuses = ["ACTIVE", "COMPLETED", "PAUSED", "CANCELLED"];
const statusOrder = { ACTIVE: 0, PAUSED: 1, COMPLETED: 2, CANCELLED: 3 };

let currentGoals = [];
let habits = [];
let habitsById = {};
let controller = null;

function clampPercent(value) {
    return Math.max(0, Math.min(100, Number(value) || 0));
}

function dueDate(goal) {
    return goal.deadline ? toDate(goal.deadline) : null;
}

function isOverdue(goal) {
    const deadline = dueDate(goal);
    if (!deadline || goal.status !== "ACTIVE") {
        return false;
    }
    const today = toDate(todayInputValue());
    return deadline < today;
}

function deadlineLabel(goal) {
    const deadline = dueDate(goal);
    if (!deadline) {
        return "No deadline";
    }
    return formatDate(goal.deadline);
}

function linkedHabitName(goal) {
    return goal.habitId ? habitsById[goal.habitId]?.name || "Linked habit unavailable" : "";
}

function goalCard(goal) {
    const progress = clampPercent(goal.progressPercent);
    const linked = linkedHabitName(goal);
    return html`
        <article class="lk-goal-card">
            <div class="lk-goal-card__head">
                <div>
                    <h2 class="lk-goal-card__title">${goal.title}</h2>
                    <p class="lk-goal-card__description">${goal.description || "No description yet."}</p>
                </div>
                ${isOverdue(goal) ? html`<span class="lk-badge lk-badge--danger">Overdue</span>` : statusBadge(goal.status)}
            </div>
            <div class="lk-goal-card__body">
                <div class="lk-goal-card__progress">
                    <div class="lk-spread lk-text-xs">
                        <span class="lk-muted">Progress</span>
                        <strong>${formatPercent(progress)}</strong>
                    </div>
                    <div class="lk-progress" aria-label="${formatPercent(progress)} complete">
                        <div class="lk-progress__bar" style="width: ${progress}%"></div>
                    </div>
                </div>
                <div class="lk-goal-meta">
                    <span class="lk-meta-text">${icon("calendar")} ${deadlineLabel(goal)}</span>
                    ${linked ? html`<span class="lk-meta-text">${icon("habits")} ${linked}</span>` : ""}
                </div>
            </div>
            <div class="lk-goal-card__foot">
                <div class="lk-cluster">
                    ${goal.status === "ACTIVE"
                        ? html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-complete-goal="${goal.id}">
                              ${icon("check")} Complete
                          </button>`
                        : ""}
                    <button class="lk-btn lk-btn--quiet lk-btn--sm" type="button" data-edit-goal="${goal.id}">
                        ${goal.status === "ACTIVE" ? "Update" : "Edit"}
                    </button>
                </div>
                <button
                    class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm"
                    type="button"
                    data-delete-goal="${goal.id}"
                    aria-label="Delete ${goal.title}"
                    title="Delete goal"
                >
                    ${icon("trash")}
                </button>
            </div>
        </article>
    `;
}

function goalForm(existing) {
    const isEdit = Boolean(existing);
    const habitOptions = [
        { value: "", label: "No linked habit" },
        ...habits.map((habit) => ({ value: String(habit.id), label: habit.name })),
    ];
    openDialog({
        title: isEdit ? "Edit goal" : "Create a goal",
        description: isEdit
            ? "Keep the target honest and the progress current."
            : "Name a finish line that is specific enough to measure.",
        wide: true,
        submitLabel: isEdit ? "Save changes" : "Create goal",
        body: formGrid(html`
            <div class="lk-form-grid__full">
                ${field({
                    label: "Goal title",
                    name: "title",
                    value: existing?.title || "",
                    required: true,
                    placeholder: "Run a 5K without stopping",
                    max: "150",
                })}
            </div>
            <div class="lk-form-grid__full">
                ${field({
                    label: "Description",
                    name: "description",
                    type: "textarea",
                    value: existing?.description || "",
                    rows: 3,
                    placeholder: "What does done look like, and why does it matter?",
                })}
            </div>
            ${field({
                label: "Linked habit",
                name: "habitId",
                type: "select",
                value: existing?.habitId != null ? String(existing.habitId) : "",
                options: habitOptions,
                hint: "Optional. Connect a daily practice to this outcome.",
            })}
            ${field({
                label: "Deadline",
                name: "deadline",
                type: "date",
                value: existing?.deadline ? dateInputValue(existing.deadline) : "",
                hint: isEdit ? "A blank field keeps the current deadline." : "Optional, but a date makes drift visible.",
            })}
            ${field({
                label: "Progress",
                name: "progressPercent",
                type: "number",
                value: String(existing?.progressPercent ?? 0),
                min: "0",
                max: "100",
                step: "1",
                hint: "Update this manually as the work moves forward.",
            })}
            ${field({
                label: "Status",
                name: "status",
                type: "select",
                value: existing?.status || "ACTIVE",
                options: goalStatuses.map((status) => ({ value: status, label: titleCase(status) })),
            })}
        `),
        onSubmit: async (form) => {
            const habitId = String(form.get("habitId") || "");
            const deadline = String(form.get("deadline") || "");
            const payload = {
                title: String(form.get("title") || "").trim(),
                description: String(form.get("description") || "").trim(),
                habitId: habitId ? Number(habitId) : null,
                deadline: deadline || null,
                status: String(form.get("status") || "ACTIVE"),
                progressPercent: Number(form.get("progressPercent") || 0),
            };
            if (isEdit) {
                await api.put(`/api/goals/${existing.id}`, payload);
                showToast("Goal updated.");
            } else {
                await api.post("/api/goals", payload);
                showToast("Goal created.");
            }
            refreshView();
        },
    });
}

function sortGoals(goals) {
    return [...goals].sort((a, b) => {
        const statusDelta = (statusOrder[a.status] ?? 9) - (statusOrder[b.status] ?? 9);
        if (statusDelta !== 0) {
            return statusDelta;
        }
        const aDeadline = dueDate(a)?.getTime() || Infinity;
        const bDeadline = dueDate(b)?.getTime() || Infinity;
        return aDeadline - bDeadline || a.title.localeCompare(b.title);
    });
}

function filterGoals(goals, filters) {
    const query = filters.query.trim().toLowerCase();
    return goals.filter((goal) => {
        if (filters.status !== "ALL" && goal.status !== filters.status) {
            return false;
        }
        if (!query) {
            return true;
        }
        return [goal.title, goal.description, linkedHabitName(goal)]
            .filter(Boolean)
            .some((value) => value.toLowerCase().includes(query));
    });
}

export async function render({ route }) {
    const filters = {
        query: queryValue("q"),
        status: queryValue("status", "ALL"),
    };
    if (!goalStatuses.includes(filters.status)) {
        filters.status = "ALL";
    }

    const [goals, habitList] = await Promise.all([api.get("/api/goals"), api.get("/api/habits")]);
    habits = habitList;
    habitsById = Object.fromEntries(habitList.map((habit) => [habit.id, habit]));
    currentGoals = sortGoals(goals);

    const active = goals.filter((goal) => goal.status === "ACTIVE");
    const completed = goals.filter((goal) => goal.status === "COMPLETED");
    const overdue = active.filter(isOverdue);
    const averageProgress = active.length
        ? Math.round(active.reduce((sum, goal) => sum + clampPercent(goal.progressPercent), 0) / active.length)
        : 0;
    const filtered = filterGoals(currentGoals, filters);

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Goals",
                description: route.description,
                actions: html`
                    <button class="lk-btn lk-btn--primary" type="button" data-new-goal>${icon("plus")} New goal</button>
                `,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "Active goals",
                    icon: "goals",
                    value: active.length,
                    meta: `${goals.length} ${pluralize(goals.length, "goal")} in total`,
                })}
                ${statCard({
                    label: "Average progress",
                    icon: "analytics",
                    value: formatPercent(averageProgress),
                    meta: "Across active goals",
                })}
                ${statCard({
                    label: "Completed",
                    icon: "check",
                    value: completed.length,
                    meta: completed.length ? "Finished and on record" : "The first one is still ahead",
                })}
                ${statCard({
                    label: "Overdue",
                    icon: "alert",
                    value: overdue.length,
                    meta: overdue.length ? "Worth revisiting the deadline" : "Every active goal is inside its date",
                })}
            </div>

            <form class="lk-filter-bar" data-goal-filter>
                ${field({
                    label: "Search",
                    name: "q",
                    type: "search",
                    value: filters.query,
                    placeholder: "Search goals…",
                })}
                ${field({
                    label: "Status",
                    name: "status",
                    type: "select",
                    value: filters.status,
                    options: [
                        { value: "ALL", label: "All statuses" },
                        ...goalStatuses.map((status) => ({ value: status, label: titleCase(status) })),
                    ],
                })}
                <div class="lk-filter-bar__actions">
                    <button class="lk-btn lk-btn--secondary" type="submit">${icon("search")} Filter</button>
                    <button class="lk-btn lk-btn--ghost" type="button" data-clear-goal-filter>Reset</button>
                </div>
            </form>

            ${goals.length === 0
                ? emptyState({
                      icon: "goals",
                      title: "No goals yet",
                      text: "Give the next stretch of work a clear finish line. You can attach a habit if the outcome depends on a daily practice.",
                      action: html`<button class="lk-btn lk-btn--primary lk-btn--sm" type="button" data-new-goal>
                          ${icon("plus")} Create your first goal
                      </button>`,
                  })
                : filtered.length === 0
                  ? emptyState({
                        icon: "search",
                        title: "No goals match these filters",
                        text: "Try a different status or search term.",
                        action: html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-clear-goal-filter>
                            Clear filters
                        </button>`,
                    })
                  : html`<div class="lk-goal-grid">${filtered.map(goalCard)}</div>`}
        </section>
    `;
}

function goalById(id) {
    return currentGoals.find((goal) => String(goal.id) === String(id));
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        async (event) => {
            if (event.target.closest("[data-new-goal]")) {
                goalForm(null);
                return;
            }

            const editButton = event.target.closest("[data-edit-goal]");
            if (editButton) {
                const goal = goalById(editButton.getAttribute("data-edit-goal"));
                if (goal) {
                    goalForm(goal);
                }
                return;
            }

            const completeButton = event.target.closest("[data-complete-goal]");
            if (completeButton) {
                const goal = goalById(completeButton.getAttribute("data-complete-goal"));
                if (!goal) {
                    return;
                }
                completeButton.disabled = true;
                try {
                    await api.put(`/api/goals/${goal.id}`, { status: "COMPLETED", progressPercent: 100 });
                    showToast("Goal completed.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                    completeButton.disabled = false;
                }
                return;
            }

            const deleteButton = event.target.closest("[data-delete-goal]");
            if (deleteButton) {
                const goal = goalById(deleteButton.getAttribute("data-delete-goal"));
                if (!goal) {
                    return;
                }
                const confirmed = await confirmAction({
                    title: `Delete "${goal.title}"?`,
                    message: "This removes the goal. Linked habits and their history are not affected.",
                    confirmLabel: "Delete goal",
                });
                if (!confirmed) {
                    return;
                }
                try {
                    await api.delete(`/api/goals/${goal.id}`);
                    showToast("Goal deleted.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                }
                return;
            }

            if (event.target.closest("[data-clear-goal-filter]")) {
                setQuery({ q: null, status: null });
            }
        },
        { signal: controller.signal }
    );

    const filterForm = root.querySelector("[data-goal-filter]");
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
        goalForm(null);
    }
}

export function unmount() {
    controller?.abort();
    controller = null;
    currentGoals = [];
    habits = [];
    habitsById = {};
}
