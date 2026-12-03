let chartPromise = null;

const chartScript = "https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js";

export const chartPalette = {
    forest: "#2c664c",
    forestSoft: "rgba(44, 102, 76, 0.14)",
    clay: "#a7502f",
    claySoft: "rgba(167, 80, 47, 0.14)",
    gold: "#c69742",
    goldSoft: "rgba(198, 151, 66, 0.18)",
    info: "#4b6f82",
    infoSoft: "rgba(75, 111, 130, 0.14)",
    line: "#ddd3c2",
    muted: "#5e6a62",
};

export function loadChart() {
    if (window.Chart) {
        applyDefaults();
        return Promise.resolve(window.Chart);
    }
    if (!chartPromise) {
        chartPromise = new Promise((resolve, reject) => {
            const script = document.createElement("script");
            script.src = chartScript;
            script.async = true;
            script.addEventListener("load", () => {
                applyDefaults();
                resolve(window.Chart);
            });
            script.addEventListener("error", () => {
                chartPromise = null;
                reject(new Error("Charts could not be loaded. Check your connection and try again."));
            });
            document.head.append(script);
        });
    }
    return chartPromise;
}

function applyDefaults() {
    if (!window.Chart) {
        return;
    }
    const styles = getComputedStyle(document.documentElement);
    const font = styles.getPropertyValue("--lk-font-body").trim() || "Manrope, sans-serif";
    window.Chart.defaults.font.family = font;
    window.Chart.defaults.font.size = 11;
    window.Chart.defaults.color = chartPalette.muted;
    window.Chart.defaults.borderColor = chartPalette.line;
    window.Chart.defaults.animation.duration = 500;
}

export function baseChartOptions({ legend = false, horizontal = false } = {}) {
    return {
        responsive: true,
        maintainAspectRatio: false,
        interaction: {
            intersect: false,
            mode: "index",
        },
        plugins: {
            legend: {
                display: legend,
                position: "bottom",
                labels: {
                    boxWidth: 8,
                    boxHeight: 8,
                    usePointStyle: true,
                    padding: 16,
                },
            },
            tooltip: {
                backgroundColor: "#132019",
                titleFont: { weight: "700" },
                padding: 10,
                cornerRadius: 8,
                displayColors: false,
            },
        },
        scales: {
            x: {
                grid: { display: false },
                ticks: { maxRotation: 0, autoSkip: true, maxTicksLimit: 8 },
                border: { display: false },
            },
            y: {
                beginAtZero: true,
                grid: { color: chartPalette.line, drawTicks: false },
                border: { display: false },
                ticks: { padding: 8, maxTicksLimit: 6 },
            },
        },
        indexAxis: horizontal ? "y" : "x",
    };
}
