import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import {
    formatClock,
    formatDate,
    formatDuration,
    formatTime,
    localDateTimeParam,
    pluralize,
    toDate,
} from "../lib/format.js";
import { baseChartOptions, chartPalette, loadChart } from "../lib/charts.js";
import { confirmAction } from "../ui/dialog.js";
import { emptyState, pageHead, refreshView, removeQuery, queryValue, statCard, statusBadge } from "../ui/page.js";
import { showToast } from "../ui/toast.js";

const presets = [15, 25, 50];

let activeSession = null;
let sessions = [];
let controller = null;
let interval = null;
let chart = null;
let chartData = [];
let starting = false;
let finishing = false;

function sessionStart(session) {
    return toDate(session.startTime);
}

function timerSnapshot() {
    if (!activeSession) {
        return null;
    }
    const start = sessionStart(activeSession);
    const planned = Math.max(0, Number(activeSession.durationSeconds) || 0);
    if (!start) {
        return { planned, elapsed: 0, remaining: planned, progress: 0, done: planned === 0 };
    }
    const elapsed = Math.max(0, Math.floor((Date.now() - start.getTime()) / 1000));
    const remaining = Math.max(0, planned - elapsed);
    return {
        planned,
        elapsed,
        remaining,
        progress: planned > 0 ? Math.min(100, (elapsed / planned) * 100) : 100,
        done: remaining === 0,
    };
}

function timerCard() {
    if (!activeSession) {
        return html`
            <section class="lk-card lk-timer-card" aria-labelledby="focus-timer-title">
                <p class="lk-page-head__kicker">Focus session</p>
                <h2 class="lk-card__title" id="focus-timer-title">Ready when you are.</h2>
                <div class="lk-timer">
                    <p class="lk-timer__value" data-focus-timer-value>25:00</p>
                    <p class="lk-timer__label">Planned focus</p>
                </div>
                <div class="lk-preset-row">
                    ${presets.map(
                        (minutes) => html`
                            <button class="lk-btn lk-btn--secondary lk-btn--sm ${minutes === 25 ? "is-active" : ""}" type="button" data-focus-preset="${minutes}">
                                ${minutes} min
                            </button>
                        `
                    )}
                    <label class="lk-cluster lk-text-xs">
                        <span class="lk-muted">Custom</span>
                        <input class="lk-input lk-input--compact" type="number" min="1" max="240" step="1" value="25" data-focus-minutes aria-label="Custom focus minutes">
                        <span class="lk-muted">min</span>
                    </label>
                </div>
                <button class="lk-btn lk-btn--primary" type="button" data-start-focus>${icon("play")} Start focus</button>
            </section>
        `;
    }

    const snapshot = timerSnapshot();
    return html`
        <section class="lk-card lk-timer-card" aria-labelledby="focus-timer-title">
            <p class="lk-page-head__kicker">Focus session</p>
            <h2 class="lk-card__title" id="focus-timer-title">${snapshot.remaining > 0 ? "Stay with one thing." : "The block is complete."}</h2>
            <div class="lk-timer">
                <p class="lk-timer__value" data-focus-timer-value>${formatClock(snapshot.remaining)}</p>
                <p class="lk-timer__label" data-focus-timer-label>
                    ${snapshot.remaining > 0 ? "Focus in progress" : "Ready to complete"}
                </p>
            </div>
            <div class="lk-timer__progress">
                <div class="lk-progress" aria-label="Session progress">
                    <div class="lk-progress__bar" data-focus-timer-bar style="width: ${snapshot.progress}%"></div>
                </div>
                <p class="lk-text-xs lk-muted" data-focus-timer-meta>
                    Started ${formatTime(activeSession.startTime)} · ${formatDuration(snapshot.planned)} planned
                </p>
            </div>
            <div class="lk-timer__actions">
                <button class="lk-btn lk-btn--ghost" type="button" data-cancel-focus>${icon("x")} Cancel</button>
                <button class="lk-btn lk-btn--primary" type="button" data-finish-focus>
                    ${icon("check")} ${snapshot.remaining > 0 ? "Finish early" : "Complete session"}
                </button>
            </div>
        </section>
    `;
}

function sessionRow(session) {
    const active = session.status === "ACTIVE";
    return html`
        <div class="lk-session-row">
            <span class="lk-icon-box">${icon(active ? "play" : session.status === "COMPLETED" ? "check" : "x")}</span>
            <div class="lk-list__main">
                <p class="lk-list__title">
                    ${formatDate(session.startTime, { weekday: "short", month: "short", day: "numeric" })}
                    <span class="lk-muted">· ${formatTime(session.startTime)}</span>
                </p>
                <p class="lk-list__sub">
                    ${active
                        ? "Session in progress"
                        : `${formatDuration(session.durationSeconds || 0)} focused${session.endTime ? ` · ended ${formatTime(session.endTime)}` : ""}`}
                </p>
            </div>
            ${statusBadge(session.status)}
        </div>
    `;
}

function recentSessions() {
    const ordered = [...sessions]
        .sort((a, b) => (sessionStart(b)?.getTime() || 0) - (sessionStart(a)?.getTime() || 0))
        .slice(0, 8);
    if (!ordered.length) {
        return emptyState({
            icon: "focus",
            title: "No focus sessions yet",
            text: "Start with a small block and let the record build from there.",
        });
    }
    return html`<div class="lk-session-list">${ordered.map(sessionRow)}</div>`;
}

async function startFocus(minutes) {
    if (starting || activeSession) {
        return;
    }
    const planned = Math.round(Number(minutes) || 0);
    if (planned < 1 || planned > 240) {
        showToast("Choose a focus length between 1 and 240 minutes.", { variant: "danger" });
        return;
    }
    starting = true;
    try {
        await api.post("/api/focus", {
            startTime: localDateTimeParam(new Date()),
            durationSeconds: planned * 60,
            status: "ACTIVE",
        });
        showToast(`${planned}-minute focus session started.`);
        refreshView();
    } catch (error) {
        showToast(error.message, { variant: "danger" });
    } finally {
        starting = false;
    }
}

async function finishFocus() {
    if (!activeSession || finishing) {
        return;
    }
    finishing = true;
    const snapshot = timerSnapshot();
    const durationSeconds = snapshot.done ? snapshot.planned : snapshot.elapsed;
    try {
        await api.put(`/api/focus/${activeSession.id}`, {
            endTime: localDateTimeParam(new Date()),
            durationSeconds,
            status: "COMPLETED",
        });
        showToast(snapshot.done ? "Focus session completed." : "Focus session saved.");
        refreshView();
    } catch (error) {
        showToast(error.message, { variant: "danger" });
    } finally {
        finishing = false;
    }
}

async function cancelFocus() {
    if (!activeSession) {
        return;
    }
    const confirmed = await confirmAction({
        title: "Cancel this focus session?",
        message: "The session will be kept in your history as cancelled and will not count toward completed focus time.",
        confirmLabel: "Cancel session",
        cancelLabel: "Keep focusing",
    });
    if (!confirmed) {
        return;
    }
    const snapshot = timerSnapshot();
    try {
        await api.put(`/api/focus/${activeSession.id}`, {
            endTime: localDateTimeParam(new Date()),
            durationSeconds: snapshot.elapsed,
            status: "CANCELLED",
        });
        showToast("Focus session cancelled.");
        refreshView();
    } catch (error) {
        showToast(error.message, { variant: "danger" });
    }
}

function updateTimerDisplay() {
    const snapshot = timerSnapshot();
    const value = document.querySelector("[data-focus-timer-value]");
    if (!snapshot || !value) {
        return;
    }
    value.textContent = formatClock(snapshot.remaining);
    const label = document.querySelector("[data-focus-timer-label]");
    if (label) {
        label.textContent = snapshot.remaining > 0 ? "Focus in progress" : "Ready to complete";
    }
    const bar = document.querySelector("[data-focus-timer-bar]");
    if (bar) {
        bar.style.width = `${snapshot.progress}%`;
    }
    const finish = document.querySelector("[data-finish-focus]");
    if (finish) {
        const nextLabel = snapshot.remaining > 0 ? "Finish early" : "Complete session";
        if (!finish.textContent.includes(nextLabel)) {
            finish.innerHTML = html`${icon("check")} ${nextLabel}`.value;
        }
    }
}

export async function render({ route }) {
    const [statistics, sessionList] = await Promise.all([
        api.get("/api/focus/statistics"),
        api.get("/api/focus"),
    ]);
    sessions = sessionList;
    activeSession =
        [...sessions]
            .filter((session) => session.status === "ACTIVE" && session.startTime)
            .sort((a, b) => (sessionStart(b)?.getTime() || 0) - (sessionStart(a)?.getTime() || 0))[0] || null;

    chartData = (statistics.last30Days || []).map((point) => ({
        label: formatDate(point.date, { month: "short", day: "numeric" }),
        value: Math.round((point.seconds || 0) / 60),
    }));

    const weekDelta = (statistics.weekSeconds || 0) - (statistics.lastWeekSeconds || 0);
    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Focus",
                description: route.description,
                actions: activeSession
                    ? html`<span class="lk-badge lk-badge--success">${icon("play")} Session in progress</span>`
                    : html`<button class="lk-btn lk-btn--primary" type="button" data-start-focus-top>${icon("play")} Start focus</button>`,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "Focus today",
                    icon: "clock",
                    value: formatDuration(statistics.todaySeconds || 0),
                    meta: `${statistics.completedSessions || 0} completed ${pluralize(statistics.completedSessions || 0, "session")}`,
                })}
                ${statCard({
                    label: "This week",
                    icon: "analytics",
                    value: formatDuration(statistics.weekSeconds || 0),
                    meta: weekDelta === 0
                        ? "Same as last week"
                        : weekDelta > 0
                          ? `${formatDuration(weekDelta)} more than last week`
                          : `${formatDuration(Math.abs(weekDelta))} less than last week`,
                })}
                ${statCard({
                    label: "This month",
                    icon: "calendar",
                    value: formatDuration(statistics.monthSeconds || 0),
                    meta: `${statistics.totalSessions || 0} sessions recorded`,
                })}
                ${statCard({
                    label: "Average session",
                    icon: "flame",
                    value: formatDuration(statistics.averageSessionSeconds || 0),
                    meta: "Across completed sessions",
                })}
            </div>

            ${timerCard()}

            <div class="lk-grid lk-grid--2">
                <section class="lk-card" aria-labelledby="focus-chart-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="focus-chart-title">Last 30 days</h2>
                            <p class="lk-card__description">Completed focus minutes per day.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">
                        ${chartData.some((point) => point.value > 0)
                            ? html`<div class="lk-chart"><canvas id="focus-chart" aria-label="Focus minutes over the last 30 days"></canvas></div>`
                            : emptyState({
                                  icon: "analytics",
                                  title: "The chart is waiting",
                                  text: "Complete a focus session and your last 30 days will appear here.",
                              })}
                    </div>
                </section>

                <section class="lk-card" aria-labelledby="recent-focus-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="recent-focus-title">Recent sessions</h2>
                            <p class="lk-card__description">The work you protected.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">${recentSessions()}</div>
                </section>
            </div>
        </section>
    `;
}

export async function mount(root) {
    controller = new AbortController();

    const minutesInput = root.querySelector("[data-focus-minutes]");
    const syncPreset = (minutes) => {
        root.querySelectorAll("[data-focus-preset]").forEach((button) => {
            button.classList.toggle("is-active", Number(button.getAttribute("data-focus-preset")) === Number(minutes));
        });
        if (minutesInput) {
            minutesInput.value = String(minutes);
        }
        const value = root.querySelector("[data-focus-timer-value]");
        if (value) {
            value.textContent = formatClock(Number(minutes) * 60);
        }
    };

    root.addEventListener(
        "click",
        async (event) => {
            const preset = event.target.closest("[data-focus-preset]");
            if (preset) {
                syncPreset(preset.getAttribute("data-focus-preset"));
                return;
            }

            if (event.target.closest("[data-start-focus]") || event.target.closest("[data-start-focus-top]")) {
                const minutes = minutesInput ? minutesInput.value : 25;
                await startFocus(minutes);
                return;
            }

            if (event.target.closest("[data-finish-focus]")) {
                await finishFocus();
                return;
            }

            if (event.target.closest("[data-cancel-focus]")) {
                await cancelFocus();
            }
        },
        { signal: controller.signal }
    );

    minutesInput?.addEventListener(
        "input",
        () => {
            root.querySelectorAll("[data-focus-preset]").forEach((button) => {
                button.classList.toggle(
                    "is-active",
                    Number(button.getAttribute("data-focus-preset")) === Number(minutesInput.value)
                );
            });
            if (!activeSession) {
                const value = root.querySelector("[data-focus-timer-value]");
                if (value) {
                    const minutes = Math.max(0, Math.min(240, Number(minutesInput.value) || 0));
                    value.textContent = formatClock(minutes * 60);
                }
            }
        },
        { signal: controller.signal }
    );

    if (activeSession) {
        updateTimerDisplay();
        interval = window.setInterval(updateTimerDisplay, 1000);
    }

    const canvas = root.querySelector("#focus-chart");
    if (canvas) {
        try {
            const Chart = await loadChart();
            const options = baseChartOptions();
            options.scales.y.ticks.callback = (value) => `${value}m`;
            options.plugins.tooltip.callbacks = {
                label: (context) => `${context.parsed.y} focus minutes`,
            };
            chart = new Chart(canvas.getContext("2d"), {
                type: "bar",
                data: {
                    labels: chartData.map((point) => point.label),
                    datasets: [
                        {
                            label: "Focus minutes",
                            data: chartData.map((point) => point.value),
                            backgroundColor: chartPalette.forestSoft,
                            hoverBackgroundColor: chartPalette.forest,
                            borderRadius: 4,
                            borderSkipped: false,
                        },
                    ],
                },
                options,
            });
        } catch (error) {
            showToast(error.message, { variant: "danger" });
        }
    }

    if (queryValue("start") === "1") {
        removeQuery("start");
        if (!activeSession) {
            await startFocus(25);
        }
    }
}

export function unmount() {
    controller?.abort();
    controller = null;
    if (interval) {
        window.clearInterval(interval);
        interval = null;
    }
    chart?.destroy();
    chart = null;
    activeSession = null;
    starting = false;
    finishing = false;
    sessions = [];
    chartData = [];
}

