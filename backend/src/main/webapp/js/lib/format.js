const dateOnlyPattern = /^(\d{4})-(\d{2})-(\d{2})$/;
const localDateTimePattern = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?$/;

export function toDate(value) {
    if (value instanceof Date) {
        return value;
    }
    if (value == null || value === "") {
        return null;
    }

    const text = String(value);
    const dateOnly = text.match(dateOnlyPattern);
    if (dateOnly) {
        return new Date(Number(dateOnly[1]), Number(dateOnly[2]) - 1, Number(dateOnly[3]));
    }

    const localDateTime = text.match(localDateTimePattern);
    if (localDateTime) {
        return new Date(
            Number(localDateTime[1]),
            Number(localDateTime[2]) - 1,
            Number(localDateTime[3]),
            Number(localDateTime[4]),
            Number(localDateTime[5]),
            Number(localDateTime[6] || 0)
        );
    }

    const parsed = new Date(text);
    return Number.isNaN(parsed.getTime()) ? null : parsed;
}

export function formatDate(value, options = {}) {
    const date = toDate(value);
    if (!date) {
        return "";
    }
    return new Intl.DateTimeFormat(undefined, {
        month: "short",
        day: "numeric",
        year: "numeric",
        ...options,
    }).format(date);
}

export function formatLongDate(value) {
    return formatDate(value, { weekday: "long", month: "long", day: "numeric", year: "numeric" });
}

export function formatTime(value) {
    const date = toDate(value);
    if (!date) {
        return "";
    }
    return new Intl.DateTimeFormat(undefined, {
        hour: "numeric",
        minute: "2-digit",
    }).format(date);
}

export function formatDateTime(value) {
    const date = toDate(value);
    if (!date) {
        return "";
    }
    return new Intl.DateTimeFormat(undefined, {
        month: "short",
        day: "numeric",
        hour: "numeric",
        minute: "2-digit",
    }).format(date);
}

export function formatDuration(totalSeconds) {
    const seconds = Math.max(0, Math.round(Number(totalSeconds) || 0));
    if (seconds < 60) {
        return `${seconds}s`;
    }

    const hours = Math.floor(seconds / 3600);
    const minutes = Math.floor((seconds % 3600) / 60);

    if (hours === 0) {
        return `${minutes}m`;
    }
    if (minutes === 0) {
        return `${hours}h`;
    }
    return `${hours}h ${minutes}m`;
}

export function formatMinutes(totalMinutes) {
    return formatDuration((Number(totalMinutes) || 0) * 60);
}

export function formatNumber(value, options = {}) {
    return new Intl.NumberFormat(undefined, options).format(Number(value) || 0);
}

export function formatPercent(value, digits = 0) {
    const number = Number(value) || 0;
    return `${number.toFixed(digits).replace(/\.0+$/, "")}%`;
}

export function relativeTime(value) {
    const date = toDate(value);
    if (!date) {
        return "";
    }

    const difference = date.getTime() - Date.now();
    const formatter = new Intl.RelativeTimeFormat(undefined, { numeric: "auto" });
    const units = [
        ["year", 1000 * 60 * 60 * 24 * 365],
        ["month", 1000 * 60 * 60 * 24 * 30],
        ["week", 1000 * 60 * 60 * 24 * 7],
        ["day", 1000 * 60 * 60 * 24],
        ["hour", 1000 * 60 * 60],
        ["minute", 1000 * 60],
    ];

    for (const [unit, milliseconds] of units) {
        if (Math.abs(difference) >= milliseconds || unit === "minute") {
            return formatter.format(Math.round(difference / milliseconds), unit);
        }
    }
    return formatter.format(0, "minute");
}

export function initials(value) {
    return String(value || "")
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map((part) => part.charAt(0))
        .join("")
        .toUpperCase();
}

export function titleCase(value) {
    return String(value || "")
        .toLowerCase()
        .replace(/(^|[\s_-])([a-z])/g, (_, separator, letter) => `${separator}${letter.toUpperCase()}`)
        .replace(/[_-]/g, " ");
}

export function todayInputValue() {
    return dateInputValue(new Date());
}

export function dateInputValue(value = new Date()) {
    const date = value instanceof Date ? value : toDate(value);
    if (!date) {
        return "";
    }
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${date.getFullYear()}-${month}-${day}`;
}

export function dateTimeInputValue(value = new Date()) {
    const date = value instanceof Date ? value : toDate(value);
    if (!date) {
        return "";
    }
    return `${dateInputValue(date)}T${String(date.getHours()).padStart(2, "0")}:${String(
        date.getMinutes()
    ).padStart(2, "0")}`;
}

export function localDateTimeParam(value = new Date()) {
    const date = value instanceof Date ? value : toDate(value);
    if (!date) {
        return "";
    }
    return `${dateInputValue(date)}T${String(date.getHours()).padStart(2, "0")}:${String(
        date.getMinutes()
    ).padStart(2, "0")}:${String(date.getSeconds()).padStart(2, "0")}`;
}

export function daysAgo(days) {
    const date = new Date();
    date.setDate(date.getDate() - Number(days || 0));
    return date;
}

export function formatTimeOfDay(value) {
    if (!value) {
        return "";
    }
    const match = String(value).match(/^(\d{1,2}):(\d{2})/);
    if (!match) {
        return String(value);
    }
    const date = new Date(2000, 0, 1, Number(match[1]), Number(match[2]));
    return new Intl.DateTimeFormat(undefined, { hour: "numeric", minute: "2-digit" }).format(date);
}

export function formatClock(totalSeconds) {
    const seconds = Math.max(0, Math.round(Number(totalSeconds) || 0));
    const hours = Math.floor(seconds / 3600);
    const minutes = Math.floor((seconds % 3600) / 60);
    const remainder = seconds % 60;
    if (hours > 0) {
        return `${hours}:${String(minutes).padStart(2, "0")}:${String(remainder).padStart(2, "0")}`;
    }
    return `${String(minutes).padStart(2, "0")}:${String(remainder).padStart(2, "0")}`;
}

export function pluralize(count, singular, plural = `${singular}s`) {
    return Number(count) === 1 ? singular : plural;
}
