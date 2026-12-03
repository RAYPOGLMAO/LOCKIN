import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import {
    formatDate,
    formatDuration,
    formatPercent,
    relativeTime,
    titleCase,
    toDate,
    todayInputValue,
} from "../lib/format.js";
import { baseChartOptions, chartPalette, loadChart } from "../lib/charts.js";
import { emptyState, pageHead, statCard, statusBadge } from "../ui/page.js";
import { showToast } from "../ui/toast.js";

let chart = null;
let controller = null;
let chartSeries = [];

function greeting() {
    const hour = new Date().getHours();
    if (hour < 12) {
        return "Good morning";
    }
    if (hour < 18) {
        return "Good afternoon";
    }
    return "Good evening";
}

function userLabel() {
    const name = document.querySelector('meta[name="lockin-user"]')?.content?.trim();
    return name || "there";
}

function habitDetail(habit) {
    const parts = [];
    if (habit.category) {
        parts.push(habit.category);
    }
    if (habit.targetValue) {
        parts.push(`${habit.targetValue}${habit.targetUnit ? ` ${habit.targetUnit}` : ""}`);
    }
    if (habit.targetFrequency) {
        parts.push(titleCase(habit.targetFrequency));
    }
    return parts.join(" · ") || titleCase(habit.habitType || "Habit");
}

function goalRows(goals) {
    if (!goals.length) {
        return emptyState({
            icon: "goals",
            title: "No active goals yet",
            text: "Set a measurable target to give the next few weeks a direction.",
            action: html`<a class="lk-btn lk-btn--secondary lk-btn--sm" href="/app/goals?new=1" data-link>Create a goal</a>`,
        });
    }

    return html`<div class="lk-list">
        ${goals.slice(0, 4).map((goal) => {
            const deadline = toDate(goal.deadline);
            const overdue = deadline && deadline < new Date() && goal.status === "ACTIVE";
            return html`
                <div class="lk-list__item lk-list__item--stacked">
                    <div class="lk-list__main">
                        <div class="lk-spread">
                            <p class="lk-list__title">${goal.title}</p>
                            ${overdue ? html`<span class="lk-badge lk-badge--danger">Overdue</span>` : statusBadge(goal.status)}
                        </div>
                        <div class="lk-progress" aria-label="Goal progress">
                            <div class="lk-progress__bar" style="width: ${Math.max(0, Math.min(100, goal.progressPercent || 0))}%"></div>
                        </div>
                        <div class="lk-spread lk-text-xs lk-muted">
                            <span>${formatPercent(goal.progressPercent || 0)} complete</span>
                            <span>${goal.deadline ? `Due ${formatDate(goal.deadline)}` : "No deadline"}</span>
                        </div>
                    </div>
                </div>
            `;
        })}
    </div>`;
}

function activityRows(activities) {
    if (!activities.length) {
        return emptyState({
            icon: "clock",
            title: "No activity yet",
            text: "Habit check-ins, journal entries, and focus sessions will appear here as you work.",
        });
    }

    return html`<div class="lk-list">
        ${activities.map(
            (item) => html`
                <div class="lk-list__item">
                    <span class="lk-activity-icon">${icon(item.icon)}</span>
                    <div class="lk-list__main">
                        <p class="lk-list__title">${item.title}</p>
                        <p class="lk-list__sub">${item.detail}</p>
                    </div>
                    <span class="lk-text-xs lk-muted lk-nowrap">${relativeTime(item.at)}</span>
                </div>
            `
        )}
    </div>`;
}

export async function render() {
    const today = todayInputValue();
    const [summary, habits, goals, focus, journal, sessions] = await Promise.all([
        api.get("/api/analytics/dashboard"),
        api.get("/api/habits"),
        api.get("/api/goals"),
        api.get("/api/focus/statistics"),
        api.get("/api/journal", { query: { page: 1, size: 4 } }),
        api.get("/api/focus"),
    ]);

    const activeHabits = habits.filter((habit) => habit.status === "ACTIVE");
    const activeGoals = goals
        .filter((goal) => goal.status === "ACTIVE")
        .sort((a, b) => {
            const aDate = a.deadline ? toDate(a.deadline)?.getTime() || Infinity : Infinity;
            const bDate = b.deadline ? toDate(b.deadline)?.getTime() || Infinity : Infinity;
            return aDate - bDate;
        });

    const habitsToday = summary.habits || {};
    const focusToday = summary.focus || {};
    const usageToday = summary.usage || {};
    const goalSummary = summary.goals || {};
    const programSummary = summary.programs || {};

    chartSeries = (focus.last30Days || []).map((point) => ({
        label: formatDate(point.date, { month: "short", day: "numeric" }),
        value: Math.round((point.seconds || 0) / 60),
    }));

    const activities = [
        ...(journal.items || []).map((entry) => ({
            icon: "journal",
            at: entry.createdAt,
            title: "Journal entry recorded",
            detail: [entry.mood, entry.trigger].filter(Boolean).join(" · ") || "A private reflection was saved.",
        })),
        ...sessions
            .filter((session) => session.status === "COMPLETED" && session.startTime)
            .map((session) => ({
                icon: "focus",
                at: session.startTime,
                title: `${formatDuration(session.durationSeconds)} focus session`,
                detail: formatDate(session.startTime, { weekday: "short", month: "short", day: "numeric" }),
            })),
    ]
        .sort((a, b) => (toDate(b.at)?.getTime() || 0) - (toDate(a.at)?.getTime() || 0))
        .slice(0, 5);

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: formatDate(today, { weekday: "long", month: "long", day: "numeric" }),
                title: `${greeting()}, ${userLabel()}.`,
                description:
                    "Here is the honest shape of today: what is kept, what needs attention, and where your time is going.",
                actions: html`
                    <a class="lk-btn lk-btn--secondary" href="/app/habits?new=1" data-link>${icon("plus")} New habit</a>
                    <a class="lk-btn lk-btn--primary" href="/app/focus?start=1" data-link>${icon("play")} Start focus</a>
                `,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "Habits today",
                    icon: "habits",
                    value: `${habitsToday.completedToday || 0}/${habitsToday.active || 0}`,
                    meta: `${formatPercent(habitsToday.todayCompletionRate || 0)} of active habits logged`,
                })}
                ${statCard({
                    label: "Focus today",
                    icon: "focus",
                    value: formatDuration(focusToday.todaySeconds || 0),
                    meta: `${formatDuration(focusToday.weekSeconds || 0)} this week`,
                })}
                ${statCard({
                    label: "Screen time",
                    icon: "usage",
                    value: formatDuration(usageToday.todaySeconds || 0),
                    meta: `${formatDuration(usageToday.weekSeconds || 0)} this week`,
                })}
                ${statCard({
                    label: "Active goals",
                    icon: "goals",
                    value: goalSummary.active || 0,
                    meta: `${programSummary.activeEnrollments || 0} active programs`,
                })}
            </div>

            <div class="lk-split">
                <section class="lk-card" aria-labelledby="today-habits-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="today-habits-title">Today's habits</h2>
                            <p class="lk-card__description">Small promises, kept in order.</p>
                        </div>
                        <a class="lk-btn lk-btn--quiet lk-btn--sm" href="/app/habits" data-link>View all</a>
                    </div>
                    <div class="lk-card__body">
                        ${activeHabits.length === 0
                            ? emptyState({
                                  icon: "habits",
                                  title: "No active habits",
                                  text: "Start with one habit you can keep today.",
                                  action: html`<a class="lk-btn lk-btn--primary lk-btn--sm" href="/app/habits?new=1" data-link>Create a habit</a>`,
                              })
                            : html`<div class="lk-list">
                                  ${activeHabits.slice(0, 6).map(
                                      (habit) => html`
                                          <div class="lk-list__item">
                                              <button
                                                  class="lk-check-button ${habit.completed ? "is-done" : ""}"
                                                  type="button"
                                                  data-complete-habit="${habit.id}"
                                                  aria-label="${habit.completed ? `${habit.name} is already logged today` : `Mark ${habit.name} complete today`}"
                                                  ${habit.completed ? "disabled" : ""}
                                              >
                                                  ${icon("check")}
                                              </button>
                                              <div class="lk-list__main">
                                                  <p class="lk-list__title ${habit.completed ? "is-done" : ""}">${habit.name}</p>
                                                  <p class="lk-list__sub">${habitDetail(habit)}</p>
                                              </div>
                                              ${habit.completed
                                                  ? html`<span class="lk-badge lk-badge--success">Logged</span>`
                                                  : html`<span class="lk-text-xs lk-muted lk-nowrap">Open</span>`}
                                          </div>
                                      `
                                  )}
                              </div>`}
                    </div>
                </section>

                <div class="lk-stack">
                    <section class="lk-card lk-card--tinted" aria-labelledby="focus-summary-title">
                        <div class="lk-card__head">
                            <div>
                                <h2 class="lk-card__title" id="focus-summary-title">Focus</h2>
                                <p class="lk-card__description">Protect one clean block before the day fills up.</p>
                            </div>
                        </div>
                        <div class="lk-card__body lk-stack">
                            <div class="lk-focus-value">${formatDuration(focus.todaySeconds || 0)}</div>
                            <div class="lk-spread lk-text-sm">
                                <span class="lk-muted">This week</span>
                                <strong>${formatDuration(focus.weekSeconds || 0)}</strong>
                            </div>
                            <div class="lk-spread lk-text-sm">
                                <span class="lk-muted">Completed sessions</span>
                                <strong>${focus.completedSessions || 0}</strong>
                            </div>
                            <a class="lk-btn lk-btn--primary lk-btn--block" href="/app/focus?start=1" data-link>${icon("play")} Begin a session</a>
                        </div>
                    </section>

                    <section class="lk-card" aria-labelledby="active-goals-title">
                        <div class="lk-card__head">
                            <div>
                                <h2 class="lk-card__title" id="active-goals-title">Active goals</h2>
                                <p class="lk-card__description">The finish lines you chose.</p>
                            </div>
                            <a class="lk-btn lk-btn--quiet lk-btn--sm" href="/app/goals" data-link>Open</a>
                        </div>
                        <div class="lk-card__body">${goalRows(activeGoals)}</div>
                    </section>
                </div>
            </div>

            <div class="lk-grid lk-grid--2">
                <section class="lk-card" aria-labelledby="focus-chart-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="focus-chart-title">Focus, last 30 days</h2>
                            <p class="lk-card__description">Minutes completed per day.</p>
                        </div>
                        <span class="lk-text-xs lk-muted lk-nowrap">${formatDuration(focus.monthSeconds || 0)} this month</span>
                    </div>
                    <div class="lk-card__body">
                        ${chartSeries.some((point) => point.value > 0)
                            ? html`<div class="lk-chart"><canvas id="dashboard-focus-chart" aria-label="Focus minutes over the last 30 days"></canvas></div>`
                            : emptyState({
                                  icon: "analytics",
                                  title: "No focus data yet",
                                  text: "Complete a focus session and the last 30 days will fill in here.",
                              })}
                    </div>
                </section>

                <section class="lk-card" aria-labelledby="recent-activity-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="recent-activity-title">Recent activity</h2>
                            <p class="lk-card__description">A short trail from across the workspace.</p>
                        </div>
                        <span class="lk-text-xs lk-muted">${formatDate(new Date(), { month: "short", day: "numeric" })}</span>
                    </div>
                    <div class="lk-card__body">${activityRows(activities)}</div>
                </section>
            </div>
        </section>
    `;
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        async (event) => {
            const button = event.target.closest("[data-complete-habit]");
            if (!button) {
                return;
            }
            const id = button.getAttribute("data-complete-habit");
            button.disabled = true;
            try {
                await api.post(`/api/habits/${id}/logs`, {
                    logDate: todayInputValue(),
                    status: "COMPLETED",
                });
                showToast("Habit logged for today.");
                document.dispatchEvent(new CustomEvent("lockin:refresh"));
            } catch (error) {
                showToast(error.message, { variant: "danger" });
                button.disabled = false;
            }
        },
        { signal: controller.signal }
    );

    const canvas = root.querySelector("#dashboard-focus-chart");
    if (!canvas) {
        return;
    }

    try {
        const Chart = await loadChart();
        const options = baseChartOptions();
        options.scales.y.ticks.callback = (value) => `${value}m`;
        options.plugins.tooltip.callbacks = {
            label: (context) => `${context.parsed.y} focus minutes`,
        };
        chart = new Chart(canvas.getContext("2d"), {
            type: "line",
            data: {
                labels: chartSeries.map((point) => point.label),
                datasets: [
                    {
                        label: "Focus minutes",
                        data: chartSeries.map((point) => point.value),
                        borderColor: chartPalette.forest,
                        backgroundColor: chartPalette.forestSoft,
                        fill: true,
                        tension: 0.35,
                        pointRadius: 0,
                        pointHoverRadius: 4,
                        borderWidth: 2,
                    },
                ],
            },
            options,
        });
    } catch (error) {
        showToast(error.message, { variant: "danger" });
    }
}

export function unmount() {
    controller?.abort();
    controller = null;
    chart?.destroy();
    chart = null;
    chartSeries = [];
}
