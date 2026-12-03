import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import {
    formatDate,
    formatDuration,
    formatPercent,
    pluralize,
} from "../lib/format.js";
import { baseChartOptions, chartPalette, loadChart } from "../lib/charts.js";
import { emptyState, pageHead, statCard, statusBadge } from "../ui/page.js";
import { showToast } from "../ui/toast.js";

let charts = [];
let series = null;

function habitTable(rows) {
    if (!rows.length) {
        return emptyState({
            icon: "habits",
            title: "No habit evidence yet",
            text: "Log a habit for a few days and its completion pattern will appear here.",
        });
    }
    return html`
        <div class="lk-table-wrap">
            <table class="lk-table">
                <thead>
                    <tr>
                        <th scope="col">Habit</th>
                        <th scope="col">Type</th>
                        <th scope="col">Logs</th>
                        <th scope="col">Completion</th>
                        <th scope="col">Streak</th>
                        <th scope="col">Last log</th>
                    </tr>
                </thead>
                <tbody>
                    ${rows.map(
                        (row) => html`
                            <tr>
                                <td>${row.name}</td>
                                <td>${statusBadge(row.habitType)}</td>
                                <td>${row.completedLogs}/${row.totalLogs}</td>
                                <td>${formatPercent(row.completionRate || 0)}</td>
                                <td>${row.currentStreak || 0}d <span class="lk-muted">/ ${row.longestStreak || 0}d</span></td>
                                <td>${row.lastLogDate ? formatDate(row.lastLogDate) : "—"}</td>
                            </tr>
                        `
                    )}
                </tbody>
            </table>
        </div>
    `;
}

function applicationList(applications) {
    if (!applications.length) {
        return emptyState({
            icon: "usage",
            title: "No application usage",
            text: "The Android client has not recorded app usage for the last 30 days.",
        });
    }
    const total = applications.reduce((sum, app) => sum + app.totalSeconds, 0);
    const max = Math.max(...applications.map((app) => app.totalSeconds), 1);
    return html`
        <div class="lk-app-list">
            ${applications.map((app) => {
                const percent = total ? (app.totalSeconds / total) * 100 : 0;
                return html`
                    <div class="lk-app-row">
                        <div class="lk-app-row__top">
                            <span>${app.applicationIdentifier}</span>
                            <span class="lk-muted">${formatDuration(app.totalSeconds)} · ${formatPercent(percent)}</span>
                        </div>
                        <div class="lk-app-bar">
                            <div class="lk-app-bar__fill" style="width: ${(app.totalSeconds / max) * 100}%"></div>
                        </div>
                    </div>
                `;
            })}
        </div>
    `;
}

function insightList(items) {
    return html`
        <div class="lk-list">
            ${items.map(
                (item) => html`
                    <div class="lk-list__item">
                        <span class="lk-activity-icon">${icon(item.icon)}</span>
                        <div class="lk-list__main">
                            <p class="lk-list__title">${item.title}</p>
                            <p class="lk-list__sub">${item.text}</p>
                        </div>
                    </div>
                `
            )}
        </div>
    `;
}

export async function render({ route }) {
    const [dashboard, habitAnalytics, focus, usage, goals] = await Promise.all([
        api.get("/api/analytics/dashboard"),
        api.get("/api/analytics/habits"),
        api.get("/api/analytics/focus"),
        api.get("/api/analytics/usage"),
        api.get("/api/goals"),
    ]);

    const habitRows = habitAnalytics.habits || [];
    const activeGoals = goals
        .filter((goal) => goal.status === "ACTIVE")
        .sort((a, b) => (b.progressPercent || 0) - (a.progressPercent || 0));
    const usageBuckets = usage.last30Days || [];
    const usageTotal = usageBuckets.reduce((sum, bucket) => sum + (bucket.totalSeconds || 0), 0);
    const focusBuckets = focus.last30Days || [];
    const focusDays = focusBuckets.filter((bucket) => (bucket.seconds || 0) > 0).length;
    const averageGoalProgress = activeGoals.length
        ? Math.round(activeGoals.reduce((sum, goal) => sum + (goal.progressPercent || 0), 0) / activeGoals.length)
        : 0;
    const bestStreak = habitRows.reduce((best, row) => Math.max(best, row.currentStreak || 0), 0);
    const mostConsistent = [...habitRows]
        .filter((row) => row.totalLogs > 0)
        .sort((a, b) => (b.completionRate || 0) - (a.completionRate || 0))[0];
    const topApplication = [...(usage.topApplications || [])].sort((a, b) => b.totalSeconds - a.totalSeconds)[0];

    series = {
        habitRows,
        focus: focusBuckets.map((bucket) => ({
            label: formatDate(bucket.date, { month: "short", day: "numeric" }),
            value: Math.round((bucket.seconds || 0) / 60),
        })),
        usage: usageBuckets.map((bucket) => ({
            label: formatDate(bucket.periodStart, { month: "short", day: "numeric" }),
            value: Math.round((bucket.totalSeconds || 0) / 60),
        })),
        goals: activeGoals.slice(0, 8).map((goal) => ({
            label: goal.title,
            value: Math.max(0, Math.min(100, goal.progressPercent || 0)),
        })),
        habitChart: [...habitRows]
            .filter((row) => row.totalLogs > 0)
            .sort((a, b) => (b.completionRate || 0) - (a.completionRate || 0))
            .slice(0, 8)
            .map((row) => ({
                label: row.name,
                value: Math.max(0, Math.min(100, row.completionRate || 0)),
            })),
    };

    const insights = [
        {
            icon: "flame",
            title: bestStreak ? `${bestStreak}-day best active streak` : "No active streak yet",
            text: bestStreak
                ? "The longest current run across your habits."
                : "A single log today begins the first chain.",
        },
        {
            icon: "habits",
            title: mostConsistent ? `${mostConsistent.name} is most consistent` : "No completion pattern yet",
            text: mostConsistent
                ? `${formatPercent(mostConsistent.completionRate)} completion across ${mostConsistent.totalLogs} ${pluralize(mostConsistent.totalLogs, "log")}.`
                : "Record a few habit logs to make this comparison meaningful.",
        },
        {
            icon: "focus",
            title: `${focusDays} focus ${pluralize(focusDays, "day")} in the last 30`,
            text: focusDays
                ? `${formatDuration(focus.monthSeconds || 0)} completed this month.`
                : "No completed focus sessions in the last 30 days.",
        },
        {
            icon: "usage",
            title: topApplication ? `${topApplication.applicationIdentifier} leads usage` : "No usage records",
            text: topApplication
                ? `${formatDuration(topApplication.totalSeconds)} recorded in the last 30 days.`
                : "Usage will appear after the Android client records screen time.",
        },
    ];

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Analytics",
                description: route.description,
                actions: html`
                    <a class="lk-btn lk-btn--secondary" href="/app/focus" data-link>${icon("focus")} Focus detail</a>
                    <a class="lk-btn lk-btn--secondary" href="/app/usage" data-link>${icon("usage")} Usage detail</a>
                `,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "Habit completion",
                    icon: "habits",
                    value: formatPercent(habitAnalytics.overall?.completionRate || 0),
                    meta: `${habitAnalytics.overall?.completedLogs || 0}/${habitAnalytics.overall?.totalLogs || 0} completed logs`,
                })}
                ${statCard({
                    label: "Focus this month",
                    icon: "focus",
                    value: formatDuration(focus.monthSeconds || 0),
                    meta: `${focus.completedSessions || 0} completed ${pluralize(focus.completedSessions || 0, "session")}`,
                })}
                ${statCard({
                    label: "Screen time, 30 days",
                    icon: "usage",
                    value: formatDuration(usageTotal),
                    meta: `Previous 30 days: ${formatDuration(usage.previous30DaysSeconds || 0)}`,
                })}
                ${statCard({
                    label: "Active goals",
                    icon: "goals",
                    value: activeGoals.length,
                    meta: activeGoals.length ? `${formatPercent(averageGoalProgress)} average progress` : "No active goals",
                })}
            </div>

            <div class="lk-grid lk-grid--2">
                <section class="lk-card" aria-labelledby="habit-chart-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="habit-chart-title">Habit completion</h2>
                            <p class="lk-card__description">Best completion rates, among habits with logs.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">
                        ${series.habitChart.length
                            ? html`<div class="lk-chart"><canvas id="analytics-habit-chart" aria-label="Habit completion rates"></canvas></div>`
                            : emptyState({
                                  icon: "habits",
                                  title: "No habit data",
                                  text: "Habit completion rates appear after you record logs.",
                              })}
                    </div>
                </section>

                <section class="lk-card" aria-labelledby="focus-chart-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="focus-chart-title">Focus momentum</h2>
                            <p class="lk-card__description">Completed focus minutes over 30 days.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">
                        ${series.focus.some((point) => point.value > 0)
                            ? html`<div class="lk-chart"><canvas id="analytics-focus-chart" aria-label="Focus minutes over 30 days"></canvas></div>`
                            : emptyState({
                                  icon: "focus",
                                  title: "No focus data",
                                  text: "Complete a focus session to start this line.",
                              })}
                    </div>
                </section>

                <section class="lk-card" aria-labelledby="usage-chart-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="usage-chart-title">Screen time</h2>
                            <p class="lk-card__description">Recorded usage minutes over 30 days.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">
                        ${series.usage.some((point) => point.value > 0)
                            ? html`<div class="lk-chart"><canvas id="analytics-usage-chart" aria-label="Usage minutes over 30 days"></canvas></div>`
                            : emptyState({
                                  icon: "usage",
                                  title: "No usage data",
                                  text: "The Android client will populate this chart when it records screen time.",
                              })}
                    </div>
                </section>

                <section class="lk-card" aria-labelledby="goal-chart-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="goal-chart-title">Goal progress</h2>
                            <p class="lk-card__description">Active goals, from closest to furthest from done.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">
                        ${series.goals.length
                            ? html`<div class="lk-chart"><canvas id="analytics-goal-chart" aria-label="Active goal progress"></canvas></div>`
                            : emptyState({
                                  icon: "goals",
                                  title: "No active goals",
                                  text: "Create a goal to see its progress beside the rest of your evidence.",
                              })}
                    </div>
                </section>
            </div>

            <section class="lk-card" aria-labelledby="habit-evidence-title">
                <div class="lk-card__head">
                    <div>
                        <h2 class="lk-card__title" id="habit-evidence-title">Habit evidence</h2>
                        <p class="lk-card__description">Completion, streaks, and the last time each habit was logged.</p>
                    </div>
                    <span class="lk-text-xs lk-muted">${habitRows.length} ${pluralize(habitRows.length, "habit")}</span>
                </div>
                <div class="lk-card__body">${habitTable(habitRows)}</div>
            </section>

            <div class="lk-grid lk-grid--2">
                <section class="lk-card" aria-labelledby="top-apps-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="top-apps-title">Top applications</h2>
                            <p class="lk-card__description">Where the last 30 days of screen time went.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">${applicationList(usage.topApplications || [])}</div>
                </section>

                <section class="lk-card" aria-labelledby="signals-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="signals-title">Signals</h2>
                            <p class="lk-card__description">Patterns worth noticing, not conclusions.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">${insightList(insights)}</div>
                </section>
            </div>
        </section>
    `;
}

export async function mount(root) {
    if (!series) {
        return;
    }

    try {
        const Chart = await loadChart();

        const createChart = (id, config) => {
            const canvas = root.querySelector(`#${id}`);
            if (canvas) {
                charts.push(new Chart(canvas.getContext("2d"), config));
            }
        };

        const habitOptions = baseChartOptions({ horizontal: true });
        habitOptions.scales.x.beginAtZero = true;
        habitOptions.scales.x.max = 100;
        habitOptions.scales.x.grid = { color: chartPalette.line, drawTicks: false };
        habitOptions.scales.x.ticks.callback = (value) => `${value}%`;
        habitOptions.scales.y.grid = { display: false };
        createChart("analytics-habit-chart", {
            type: "bar",
            data: {
                labels: series.habitChart.map((point) => point.label),
                datasets: [
                    {
                        label: "Completion",
                        data: series.habitChart.map((point) => point.value),
                        backgroundColor: chartPalette.forestSoft,
                        hoverBackgroundColor: chartPalette.forest,
                        borderRadius: 4,
                        borderSkipped: false,
                    },
                ],
            },
            options: habitOptions,
        });

        const focusOptions = baseChartOptions();
        focusOptions.scales.y.ticks.callback = (value) => `${value}m`;
        createChart("analytics-focus-chart", {
            type: "line",
            data: {
                labels: series.focus.map((point) => point.label),
                datasets: [
                    {
                        label: "Focus minutes",
                        data: series.focus.map((point) => point.value),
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
            options: focusOptions,
        });

        const usageOptions = baseChartOptions();
        usageOptions.scales.y.ticks.callback = (value) => `${value}m`;
        createChart("analytics-usage-chart", {
            type: "bar",
            data: {
                labels: series.usage.map((point) => point.label),
                datasets: [
                    {
                        label: "Usage minutes",
                        data: series.usage.map((point) => point.value),
                        backgroundColor: chartPalette.goldSoft,
                        hoverBackgroundColor: chartPalette.gold,
                        borderRadius: 4,
                        borderSkipped: false,
                    },
                ],
            },
            options: usageOptions,
        });

        const goalOptions = baseChartOptions({ horizontal: true });
        goalOptions.scales.x.beginAtZero = true;
        goalOptions.scales.x.max = 100;
        goalOptions.scales.x.grid = { color: chartPalette.line, drawTicks: false };
        goalOptions.scales.x.ticks.callback = (value) => `${value}%`;
        goalOptions.scales.y.grid = { display: false };
        createChart("analytics-goal-chart", {
            type: "bar",
            data: {
                labels: series.goals.map((point) => point.label),
                datasets: [
                    {
                        label: "Progress",
                        data: series.goals.map((point) => point.value),
                        backgroundColor: chartPalette.claySoft,
                        hoverBackgroundColor: chartPalette.clay,
                        borderRadius: 4,
                        borderSkipped: false,
                    },
                ],
            },
            options: goalOptions,
        });
    } catch (error) {
        showToast(error.message, { variant: "danger" });
    }

}

export function unmount() {
    charts.forEach((instance) => instance.destroy());
    charts = [];
    series = null;
}

