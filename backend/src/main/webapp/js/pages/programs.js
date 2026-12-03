import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import { formatDate, formatPercent, pluralize } from "../lib/format.js";
import { confirmAction, openDialog } from "../ui/dialog.js";
import {
    emptyState,
    field,
    formGrid,
    pageHead,
    queryValue,
    refreshView,
    removeQuery,
    sectionHead,
    setQuery,
    statCard,
    statusBadge,
} from "../ui/page.js";
import { showToast } from "../ui/toast.js";

let programs = [];
let enrollments = [];
let programsById = {};
let currentUser = null;
let controller = null;

function isCreator(program) {
    return currentUser && Number(program.creatorId) === Number(currentUser.id);
}

function tasksFor(program) {
    return [...(program.tasks || [])].sort((a, b) => a.dayNumber - b.dayNumber || a.id - b.id);
}

function isTaskDone(enrollment, taskId) {
    return Boolean(enrollment?.completedTaskIds?.some((id) => Number(id) === Number(taskId)));
}

function programMatches(program, query) {
    if (!query) {
        return true;
    }
    const text = `${program.title} ${program.description || ""}`.toLowerCase();
    return text.includes(query.toLowerCase());
}

function taskRow(program, task, enrollment) {
    const done = isTaskDone(enrollment, task.id);
    const canComplete = enrollment?.status === "ACTIVE" && !done;
    const creator = isCreator(program);
    return html`
        <div class="lk-task ${done ? "is-done" : ""}">
            ${canComplete
                ? html`<button
                      class="lk-task__check"
                      type="button"
                      data-complete-task="${task.id}"
                      data-enrollment="${enrollment.id}"
                      aria-label="Mark ${task.title} complete"
                      title="Mark task complete"
                  >
                      ${icon("check")}
                  </button>`
                : html`<span class="lk-task__check">${done ? icon("check") : html`<span>${task.dayNumber}</span>`}</span>`}
            <div class="lk-task__body">
                <p class="lk-task__title">${task.title}</p>
                <p class="lk-task__meta">
                    Day ${task.dayNumber}${task.description ? ` · ${task.description}` : ""}
                </p>
            </div>
            ${creator
                ? html`<div class="lk-task__actions">
                      <button
                          class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm"
                          type="button"
                          data-edit-task="${task.id}"
                          data-program="${program.id}"
                          aria-label="Edit ${task.title}"
                          title="Edit task"
                      >
                          ${icon("edit")}
                      </button>
                      <button
                          class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm"
                          type="button"
                          data-delete-task="${task.id}"
                          data-program="${program.id}"
                          aria-label="Delete ${task.title}"
                          title="Delete task"
                      >
                          ${icon("trash")}
                      </button>
                  </div>`
                : ""}
        </div>
    `;
}

function programTasks(program, enrollment) {
    const tasks = tasksFor(program);
    if (!tasks.length) {
        return html`<p class="lk-text-xs lk-muted">No tasks have been added to this program yet.</p>`;
    }
    const visible = enrollment || isCreator(program) ? tasks : tasks.slice(0, 4);
    return html`
        <div class="lk-program-card__tasks">
            ${visible.map((task) => taskRow(program, task, enrollment))}
        </div>
        ${!enrollment && !isCreator(program) && tasks.length > visible.length
            ? html`<p class="lk-text-xs lk-muted">And ${tasks.length - visible.length} more ${pluralize(tasks.length - visible.length, "task")}.</p>`
            : ""}
    `;
}

function creatorActions(program) {
    if (!isCreator(program)) {
        return "";
    }
    return html`
        <button class="lk-btn lk-btn--quiet lk-btn--sm" type="button" data-edit-program="${program.id}">Edit</button>
        <button class="lk-btn lk-btn--ghost lk-btn--icon lk-btn--sm" type="button" data-delete-program="${program.id}" aria-label="Delete ${program.title}" title="Delete program">
            ${icon("trash")}
        </button>
    `;
}

function enrolledCard(enrollment) {
    const program = programsById[enrollment.programId];
    if (!program) {
        return "";
    }
    const progress = Math.max(0, Math.min(100, Number(enrollment.progressPercent) || 0));
    return html`
        <article class="lk-program-card">
            <div class="lk-program-card__head">
                <div>
                    <h3 class="lk-program-card__title">${program.title}</h3>
                    <p class="lk-program-card__description">${program.description || "No description yet."}</p>
                </div>
                ${statusBadge(enrollment.status)}
            </div>
            <div class="lk-program-card__body">
                <div class="lk-program-card__progress">
                    <div class="lk-spread lk-text-xs">
                        <span class="lk-muted">${enrollment.completedTasks} of ${enrollment.totalTasks} tasks</span>
                        <strong>${formatPercent(progress)}</strong>
                    </div>
                    <div class="lk-progress" aria-label="${formatPercent(progress)} complete">
                        <div class="lk-progress__bar" style="width: ${progress}%"></div>
                    </div>
                </div>
                <div class="lk-program-meta">
                    <span class="lk-meta-text">${icon("calendar")} Started ${formatDate(enrollment.startDate)}</span>
                    <span class="lk-meta-text">${icon("clock")} ${program.durationDays} days</span>
                    ${enrollment.endDate ? html`<span class="lk-meta-text">${icon("check")} Finished ${formatDate(enrollment.endDate)}</span>` : ""}
                </div>
                ${programTasks(program, enrollment)}
            </div>
            <div class="lk-program-card__foot">
                <span class="lk-badge lk-badge--success">Enrolled</span>
                <div class="lk-cluster">
                    ${isCreator(program)
                        ? html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-add-task="${program.id}">
                              ${icon("plus")} Add task
                          </button>`
                        : ""}
                    ${creatorActions(program)}
                </div>
            </div>
        </article>
    `;
}

function catalogCard(program) {
    const tasks = tasksFor(program);
    return html`
        <article class="lk-program-card">
            <div class="lk-program-card__head">
                <div>
                    <h3 class="lk-program-card__title">${program.title}</h3>
                    <p class="lk-program-card__description">${program.description || "No description yet."}</p>
                </div>
                ${isCreator(program) ? html`<span class="lk-badge lk-badge--accent">Yours</span>` : ""}
            </div>
            <div class="lk-program-card__body">
                <div class="lk-program-meta">
                    <span class="lk-meta-text">${icon("calendar")} ${program.durationDays} days</span>
                    <span class="lk-meta-text">${icon("check")} ${tasks.length} ${pluralize(tasks.length, "task")}</span>
                </div>
                ${programTasks(program, null)}
            </div>
            <div class="lk-program-card__foot">
                <button class="lk-btn lk-btn--primary lk-btn--sm" type="button" data-enroll-program="${program.id}">
                    ${icon("plus")} Enroll
                </button>
                <div class="lk-cluster">
                    ${isCreator(program)
                        ? html`<button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-add-task="${program.id}">
                              ${icon("plus")} Add task
                          </button>`
                        : ""}
                    ${creatorActions(program)}
                </div>
            </div>
        </article>
    `;
}

function programForm(existing) {
    const isEdit = Boolean(existing);
    openDialog({
        title: isEdit ? "Edit program" : "Create a program",
        description: isEdit
            ? "Update the frame around the work."
            : "Start with the shape of the program. Tasks can be added next.",
        wide: true,
        submitLabel: isEdit ? "Save changes" : "Create program",
        body: formGrid(html`
            <div class="lk-form-grid__full">
                ${field({
                    label: "Program title",
                    name: "title",
                    value: existing?.title || "",
                    required: true,
                    placeholder: "A calmer morning",
                    max: "150",
                })}
            </div>
            <div class="lk-form-grid__full">
                ${field({
                    label: "Description",
                    name: "description",
                    type: "textarea",
                    value: existing?.description || "",
                    rows: 4,
                    placeholder: "What the program is for and what a member will practice.",
                })}
            </div>
            ${field({
                label: "Duration in days",
                name: "durationDays",
                type: "number",
                value: String(existing?.durationDays ?? 21),
                required: true,
                min: "1",
                max: "365",
                step: "1",
                hint: "Tasks must fit within this range.",
            })}
        `),
        onSubmit: async (form) => {
            const payload = {
                title: String(form.get("title") || "").trim(),
                description: String(form.get("description") || "").trim(),
                durationDays: Number(form.get("durationDays") || 0),
                tasks: null,
            };
            if (isEdit) {
                await api.put(`/api/programs/${existing.id}`, payload);
                showToast("Program updated.");
            } else {
                await api.post("/api/programs", payload);
                showToast("Program created. Add tasks when you are ready.");
            }
            refreshView();
        },
    });
}

function taskForm(program, existing) {
    const isEdit = Boolean(existing);
    const nextDay = Math.min(program.durationDays, Math.max(1, ...tasksFor(program).map((task) => task.dayNumber + 1)));
    openDialog({
        title: isEdit ? "Edit task" : `Add a task to ${program.title}`,
        description: "A task should be clear enough to know when it is done.",
        wide: true,
        submitLabel: isEdit ? "Save task" : "Add task",
        body: formGrid(html`
            <div class="lk-form-grid__full">
                ${field({
                    label: "Task title",
                    name: "title",
                    value: existing?.title || "",
                    required: true,
                    placeholder: "Write one page by hand",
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
                    placeholder: "Optional context or a completion standard.",
                })}
            </div>
            ${field({
                label: "Day number",
                name: "dayNumber",
                type: "number",
                value: String(existing?.dayNumber ?? nextDay),
                required: true,
                min: "1",
                max: String(program.durationDays),
                step: "1",
            })}
        `),
        onSubmit: async (form) => {
            const payload = {
                title: String(form.get("title") || "").trim(),
                description: String(form.get("description") || "").trim(),
                dayNumber: Number(form.get("dayNumber") || 1),
            };
            if (isEdit) {
                await api.put(`/api/programs/${program.id}/tasks/${existing.id}`, payload);
                showToast("Task updated.");
            } else {
                await api.post(`/api/programs/${program.id}/tasks`, payload);
                showToast("Task added.");
            }
            refreshView();
        },
    });
}

function programById(id) {
    return programsById[id];
}

export async function render({ route }) {
    const query = queryValue("q").trim();
    const [programList, enrollmentList, user] = await Promise.all([
        api.get("/api/programs"),
        api.get("/api/enrollments"),
        api.get("/api/users/me"),
    ]);
    programs = programList;
    enrollments = enrollmentList;
    currentUser = user;
    programsById = Object.fromEntries(programs.map((program) => [program.id, program]));

    const activeEnrollments = enrollments.filter((enrollment) => enrollment.status === "ACTIVE");
    const completedEnrollments = enrollments.filter((enrollment) => enrollment.status === "COMPLETED");
    const enrolledProgramIds = new Set(enrollments.map((enrollment) => Number(enrollment.programId)));
    const available = programs.filter((program) => !enrolledProgramIds.has(Number(program.id)));
    const filteredEnrollments = enrollments.filter((enrollment) => {
        const program = programById(enrollment.programId);
        return program && programMatches(program, query);
    });
    const filteredAvailable = available.filter((program) => programMatches(program, query));

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Programs",
                description: route.description,
                actions: html`
                    <button class="lk-btn lk-btn--primary" type="button" data-new-program>${icon("plus")} Create program</button>
                `,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "Available",
                    icon: "programs",
                    value: programs.length,
                    meta: `${available.length} not yet started`,
                })}
                ${statCard({
                    label: "Active programs",
                    icon: "play",
                    value: activeEnrollments.length,
                    meta: `${enrollments.length} ${pluralize(enrollments.length, "enrollment")} in total`,
                })}
                ${statCard({
                    label: "Tasks completed",
                    icon: "check",
                    value: enrollments.reduce((sum, enrollment) => sum + (enrollment.completedTasks || 0), 0),
                    meta: "Across your enrolled programs",
                })}
                ${statCard({
                    label: "Finished",
                    icon: "goals",
                    value: completedEnrollments.length,
                    meta: completedEnrollments.length ? "Programs seen through" : "No completed programs yet",
                })}
            </div>

            <form class="lk-filter-bar" data-program-filter>
                ${field({
                    label: "Search",
                    name: "q",
                    type: "search",
                    value: query,
                    placeholder: "Search programs…",
                })}
                <div class="lk-filter-bar__actions">
                    <button class="lk-btn lk-btn--secondary" type="submit">${icon("search")} Filter</button>
                    <button class="lk-btn lk-btn--ghost" type="button" data-clear-program-filter>Reset</button>
                </div>
            </form>

            ${programs.length === 0
                ? emptyState({
                      icon: "programs",
                      title: "No programs yet",
                      text: "Create a structured path for yourself, or wait for a program to appear here.",
                      action: html`<button class="lk-btn lk-btn--primary lk-btn--sm" type="button" data-new-program>
                          ${icon("plus")} Create the first program
                      </button>`,
                  })
                : html`
                      <div class="lk-program-section">
                          ${sectionHead({
                              title: "Your programs",
                              meta: `${filteredEnrollments.length} ${pluralize(filteredEnrollments.length, "program")}`,
                          })}
                          ${filteredEnrollments.length
                              ? html`<div class="lk-program-grid">${filteredEnrollments.map(enrolledCard)}</div>`
                              : emptyState({
                                    icon: "programs",
                                    title: query ? "No enrolled programs match" : "You are not enrolled yet",
                                    text: query
                                        ? "Try a broader search, or explore the catalog below."
                                        : "Choose a program below and begin with its first task.",
                                })}
                      </div>

                      <div class="lk-program-section">
                          ${sectionHead({
                              title: "Explore",
                              meta: `${filteredAvailable.length} available`,
                          })}
                          ${filteredAvailable.length
                              ? html`<div class="lk-program-grid">${filteredAvailable.map(catalogCard)}</div>`
                              : emptyState({
                                    icon: "check",
                                    title: query ? "No available programs match" : "You are enrolled in everything",
                                    text: query
                                        ? "Try a different search term."
                                        : "New programs will appear here when they are created.",
                                })}
                      </div>
                  `}
        </section>
    `;
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        async (event) => {
            if (event.target.closest("[data-new-program]")) {
                programForm(null);
                return;
            }

            const editProgram = event.target.closest("[data-edit-program]");
            if (editProgram) {
                const program = programById(editProgram.getAttribute("data-edit-program"));
                if (program) {
                    programForm(program);
                }
                return;
            }

            const deleteProgram = event.target.closest("[data-delete-program]");
            if (deleteProgram) {
                const program = programById(deleteProgram.getAttribute("data-delete-program"));
                if (!program) {
                    return;
                }
                const confirmed = await confirmAction({
                    title: `Delete "${program.title}"?`,
                    message: "This removes the program, its tasks, and any enrollment progress attached to it. This cannot be undone.",
                    confirmLabel: "Delete program",
                });
                if (!confirmed) {
                    return;
                }
                try {
                    await api.delete(`/api/programs/${program.id}`);
                    showToast("Program deleted.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                }
                return;
            }

            const addTask = event.target.closest("[data-add-task]");
            if (addTask) {
                const program = programById(addTask.getAttribute("data-add-task"));
                if (program) {
                    taskForm(program, null);
                }
                return;
            }

            const editTask = event.target.closest("[data-edit-task]");
            if (editTask) {
                const program = programById(editTask.getAttribute("data-program"));
                const task = program && tasksFor(program).find((entry) => String(entry.id) === editTask.getAttribute("data-edit-task"));
                if (program && task) {
                    taskForm(program, task);
                }
                return;
            }

            const deleteTask = event.target.closest("[data-delete-task]");
            if (deleteTask) {
                const program = programById(deleteTask.getAttribute("data-program"));
                const task = program && tasksFor(program).find((entry) => String(entry.id) === deleteTask.getAttribute("data-delete-task"));
                if (!program || !task) {
                    return;
                }
                const confirmed = await confirmAction({
                    title: `Delete "${task.title}"?`,
                    message: "This removes the task from the program. Completion records for this task are removed too.",
                    confirmLabel: "Delete task",
                });
                if (!confirmed) {
                    return;
                }
                try {
                    await api.delete(`/api/programs/${program.id}/tasks/${task.id}`);
                    showToast("Task deleted.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                }
                return;
            }

            const enrollButton = event.target.closest("[data-enroll-program]");
            if (enrollButton) {
                const program = programById(enrollButton.getAttribute("data-enroll-program"));
                if (!program) {
                    return;
                }
                enrollButton.disabled = true;
                try {
                    await api.post(`/api/programs/${program.id}/enroll`);
                    showToast(`Enrolled in ${program.title}.`);
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                    enrollButton.disabled = false;
                }
                return;
            }

            const completeButton = event.target.closest("[data-complete-task]");
            if (completeButton) {
                const enrollmentId = completeButton.getAttribute("data-enrollment");
                const taskId = completeButton.getAttribute("data-complete-task");
                completeButton.disabled = true;
                try {
                    await api.post(`/api/enrollments/${enrollmentId}/tasks/${taskId}/complete`);
                    showToast("Task completed.");
                    refreshView();
                } catch (error) {
                    showToast(error.message, { variant: "danger" });
                    completeButton.disabled = false;
                }
                return;
            }

            if (event.target.closest("[data-clear-program-filter]")) {
                setQuery({ q: null });
            }
        },
        { signal: controller.signal }
    );

    const filterForm = root.querySelector("[data-program-filter]");
    filterForm?.addEventListener(
        "submit",
        (event) => {
            event.preventDefault();
            const form = new FormData(filterForm);
            setQuery({ q: String(form.get("q") || "").trim() || null });
        },
        { signal: controller.signal }
    );

    if (queryValue("new") === "1") {
        removeQuery("new");
        programForm(null);
    }
}

export function unmount() {
    controller?.abort();
    controller = null;
    programs = [];
    enrollments = [];
    programsById = {};
    currentUser = null;
}
