import { api } from "../lib/api.js";
import { html } from "../lib/dom.js";
import { icon } from "../lib/icons.js";
import {
    dateInputValue,
    daysAgo,
    formatDate,
    formatDateTime,
    formatDuration,
    formatPercent,
    toDate,
    todayInputValue,
} from "../lib/format.js";
import { baseChartOptions, chartPalette, loadChart } from "../lib/charts.js";
import {
    emptyState,
    field,
    pageHead,
    queryValue,
    setQuery,
    statCard,
} from "../ui/page.js";
import { showToast } from "../ui/toast.js";

const pageSize = 12;

let chart = null;
let chartData = [];
let controller = null;

function applicationRows(applications, totalSeconds) {
    if (!applications.length) {
        return emptyState({
            icon: "usage",
            title: "No application totals",
            text: "Once the Android client records usage, the app breakdown will appear here.",
        });
    }
    const max = Math.max(...applications.map((app) => app.totalSeconds || 0), 1);
    return html`
        <div class="lk-app-list">
            ${applications.map((app) => {
                const percent = totalSeconds ? (app.totalSeconds / totalSeconds) * 100 : 0;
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

function recordsTable(records) {
    if (!records.length) {
        return emptyState({
            icon: "usage",
            title: "No usage records in this range",
            text: "Try a wider date range or clear the application filter. Usage is recorded by the Android client.",
        });
    }
    return html`
        <div class="lk-table-wrap">
            <table class="lk-table">
                <thead>
                    <tr>
                        <th scope="col">Application</th>
                        <th scope="col">Date</th>
                        <th scope="col">Usage</th>
                        <th scope="col">Recorded</th>
                    </tr>
                </thead>
                <tbody>
                    ${records.map(
                        (record) => html`
                            <tr>
                                <td>${record.applicationIdentifier}</td>
                                <td>${formatDate(record.usageDate)}</td>
                                <td>${formatDuration(record.usageDurationSeconds)}</td>
                                <td class="lk-muted">${formatDateTime(record.createdAt)}</td>
                            </tr>
                        `
                    )}
                </tbody>
            </table>
        </div>
    `;
}

function pagination(page, total, size) {
    const totalPages = Math.max(1, Math.ceil(total / size));
    return html`
        <div class="lk-pagination">
            <span class="lk-page-numbers">Page ${page} of ${totalPages} · ${total} records</span>
            <div class="lk-cluster">
                <button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-usage-page="${page - 1}" ${page <= 1 ? "disabled" : ""}>
                    Previous
                </button>
                <button class="lk-btn lk-btn--secondary lk-btn--sm" type="button" data-usage-page="${page + 1}" ${page >= totalPages ? "disabled" : ""}>
                    Next
                </button>
            </div>
        </div>
    `;
}

function comparisonText(total, previous) {
    if (total === 0 && previous === 0) {
        return "No usage recorded in either period";
    }
    if (previous === 0) {
        return "No previous-period data to compare";
    }
    const delta = total - previous;
    if (delta === 0) {
        return "Exactly the same as the previous period";
    }
    return delta > 0
        ? `${formatDuration(delta)} more than the previous period`
        : `${formatDuration(Math.abs(delta))} less than the previous period`;
}

export async function render({ route }) {
    const today = todayInputValue();
    const defaultFrom = dateInputValue(daysAgo(29));
    const from = queryValue("from", defaultFrom);
    const to = queryValue("to", today);
    const application = queryValue("application");
    const period = ["DAY", "WEEK", "MONTH"].includes(queryValue("period", "DAY"))
        ? queryValue("period", "DAY")
        : "DAY";
    const requestedPage = Math.max(1, Number(queryValue("page", "1")) || 1);

    const [statistics, recordsPage] = await Promise.all([
        api.get("/api/usage/statistics", { query: { from, to, period } }),
        api.get("/api/usage", {
            query: { from, to, application, page: requestedPage, size: pageSize },
        }),
    ]);

    const days = Math.max(1, Math.round(((toDate(to)?.getTime() || 0) - (toDate(from)?.getTime() || 0)) / 86400000) + 1);
    const averageSeconds = Math.round((statistics.totalSeconds || 0) / days);
    const topApplication = [...(statistics.byApplication || [])].sort((a, b) => b.totalSeconds - a.totalSeconds)[0];

    chartData = (statistics.buckets || []).map((bucket) => ({
        label: formatDate(bucket.periodStart, { month: "short", day: "numeric" }),
        value: Math.round((bucket.totalSeconds || 0) / 60),
    }));

    return html`
        <section class="lk-page" aria-labelledby="page-title">
            ${pageHead({
                kicker: route.kicker,
                title: "Usage",
                description: route.description,
            })}

            <div class="lk-stat-grid">
                ${statCard({
                    label: "Total screen time",
                    icon: "usage",
                    value: formatDuration(statistics.totalSeconds || 0),
                    meta: `${formatDate(statistics.from)} – ${formatDate(statistics.to)}`,
                })}
                ${statCard({
                    label: "Daily average",
                    icon: "clock",
                    value: formatDuration(averageSeconds),
                    meta: `Across ${days} ${days === 1 ? "day" : "days"}`,
                })}
                ${statCard({
                    label: "Previous period",
                    icon: "analytics",
                    value: formatDuration(statistics.previousPeriodSeconds || 0),
                    meta: comparisonText(statistics.totalSeconds || 0, statistics.previousPeriodSeconds || 0),
                })}
                ${statCard({
                    label: "Top application",
                    icon: "alert",
                    value: topApplication ? topApplication.applicationIdentifier : "None",
                    meta: topApplication ? formatDuration(topApplication.totalSeconds) : "No app totals in this range",
                })}
            </div>

            <form class="lk-filter-bar" data-usage-filter>
                ${field({
                    label: "From",
                    name: "from",
                    type: "date",
                    value: from,
                    max: to,
                })}
                ${field({
                    label: "To",
                    name: "to",
                    type: "date",
                    value: to,
                    min: from,
                    max: today,
                })}
                ${field({
                    label: "Application",
                    name: "application",
                    type: "text",
                    value: application,
                    placeholder: "com.instagram.android",
                })}
                ${field({
                    label: "Group by",
                    name: "period",
                    type: "select",
                    value: period,
                    options: [
                        { value: "DAY", label: "Day" },
                        { value: "WEEK", label: "Week" },
                        { value: "MONTH", label: "Month" },
                    ],
                })}
                <div class="lk-filter-bar__actions">
                    <button class="lk-btn lk-btn--secondary" type="submit">${icon("search")} Apply</button>
                    <button class="lk-btn lk-btn--ghost" type="button" data-clear-usage-filter>Reset</button>
                </div>
            </form>

            <div class="lk-grid lk-grid--2">
                <section class="lk-card" aria-labelledby="usage-chart-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="usage-chart-title">Usage over time</h2>
                            <p class="lk-card__description">Minutes recorded per ${period.toLowerCase()}.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">
                        ${chartData.some((point) => point.value > 0)
                            ? html`<div class="lk-chart"><canvas id="usage-chart" aria-label="Usage minutes over time"></canvas></div>`
                            : emptyState({
                                  icon: "analytics",
                                  title: "No usage to chart",
                                  text: "The Android client will populate this range as it records screen time.",
                              })}
                    </div>
                </section>

                <section class="lk-card" aria-labelledby="app-breakdown-title">
                    <div class="lk-card__head">
                        <div>
                            <h2 class="lk-card__title" id="app-breakdown-title">By application</h2>
                            <p class="lk-card__description">Where the recorded time went.</p>
                        </div>
                    </div>
                    <div class="lk-card__body">
                        ${applicationRows(statistics.byApplication || [], statistics.totalSeconds || 0)}
                    </div>
                </section>
            </div>

            <section class="lk-card" aria-labelledby="usage-history-title">
                <div class="lk-card__head">
                    <div>
                        <h2 class="lk-card__title" id="usage-history-title">Usage history</h2>
                        <p class="lk-card__description">Raw records from the selected range.</p>
                    </div>
                    <span class="lk-badge lk-badge--info">Android sourced</span>
                </div>
                <div class="lk-card__body">
                    ${recordsTable(recordsPage.items || [])}
                    ${recordsPage.total > 0 ? pagination(recordsPage.page, recordsPage.total, recordsPage.size) : ""}
                </div>
            </section>
        </section>
    `;
}

export async function mount(root) {
    controller = new AbortController();

    root.addEventListener(
        "click",
        (event) => {
            const pageButton = event.target.closest("[data-usage-page]");
            if (pageButton) {
                const page = Math.max(1, Number(pageButton.getAttribute("data-usage-page")) || 1);
                setQuery({ page: page === 1 ? null : page });
                return;
            }

            if (event.target.closest("[data-clear-usage-filter]")) {
                setQuery({ from: null, to: null, application: null, period: null, page: null });
            }
        },
        { signal: controller.signal }
    );

    const filterForm = root.querySelector("[data-usage-filter]");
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
                from: from || null,
                to: to || null,
                application: String(form.get("application") || "").trim() || null,
                period: String(form.get("period") || "DAY") === "DAY" ? null : String(form.get("period")),
                page: null,
            });
        },
        { signal: controller.signal }
    );

    const canvas = root.querySelector("#usage-chart");
    if (canvas) {
        try {
            const Chart = await loadChart();
            const options = baseChartOptions();
            options.scales.y.ticks.callback = (value) => `${value}m`;
            options.plugins.tooltip.callbacks = {
                label: (context) => `${context.parsed.y} usage minutes`,
            };
            chart = new Chart(canvas.getContext("2d"), {
                type: "bar",
                data: {
                    labels: chartData.map((point) => point.label),
                    datasets: [
                        {
                            label: "Usage minutes",
                            data: chartData.map((point) => point.value),
                            backgroundColor: chartPalette.goldSoft,
                            hoverBackgroundColor: chartPalette.gold,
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
}

export function unmount() {
    controller?.abort();
    controller = null;
    chart?.destroy();
    chart = null;
    chartData = [];
}
