const contextPath = document.querySelector('meta[name="lockin-context"]')?.content || "";
const csrfToken = document.querySelector('meta[name="lockin-csrf"]')?.content || "";

export class ApiError extends Error {
    constructor(message, status, payload) {
        super(message);
        this.name = "ApiError";
        this.status = status;
        this.payload = payload;
    }
}

function buildUrl(path, query) {
    const base = path.startsWith("http") ? path : `${contextPath}${path.startsWith("/") ? "" : "/"}${path}`;
    const url = new URL(base, window.location.origin);
    if (query) {
        Object.entries(query).forEach(([key, value]) => {
            if (value !== undefined && value !== null && value !== "") {
                url.searchParams.set(key, String(value));
            }
        });
    }
    return url;
}

async function request(path, { method = "GET", body, query, headers = {}, signal } = {}) {
    const requestHeaders = {
        Accept: "application/json",
        ...headers,
    };

    if (body !== undefined && body !== null && !(body instanceof FormData)) {
        requestHeaders["Content-Type"] = "application/json";
    }

    if (csrfToken && !["GET", "HEAD", "OPTIONS"].includes(method.toUpperCase())) {
        requestHeaders["X-CSRF-Token"] = csrfToken;
    }

    const response = await fetch(buildUrl(path, query), {
        method,
        credentials: "same-origin",
        headers: requestHeaders,
        body:
            body === undefined || body === null
                ? undefined
                : body instanceof FormData
                  ? body
                  : JSON.stringify(body),
        signal,
    });

    if (response.status === 204) {
        return null;
    }

    const text = await response.text();
    let payload = null;

    if (text) {
        try {
            payload = JSON.parse(text);
        } catch {
            payload = null;
        }
    }

    if (response.status === 401) {
        document.dispatchEvent(new CustomEvent("lockin:unauthorized"));
    }

    if (!response.ok || (payload && payload.success === false)) {
        const message =
            (payload && (payload.message || payload.error)) ||
            (response.status === 401
                ? "Your session has expired. Sign in again."
                : "Something went wrong. Please try again.");
        throw new ApiError(message, response.status, payload);
    }

    if (payload && Object.prototype.hasOwnProperty.call(payload, "data")) {
        return payload.data;
    }

    return payload;
}

export const api = {
    get: (path, options = {}) => request(path, { ...options, method: "GET" }),
    post: (path, body, options = {}) => request(path, { ...options, method: "POST", body }),
    put: (path, body, options = {}) => request(path, { ...options, method: "PUT", body }),
    patch: (path, body, options = {}) => request(path, { ...options, method: "PATCH", body }),
    delete: (path, options = {}) => request(path, { ...options, method: "DELETE" }),
};

export function getContextPath() {
    return contextPath;
}
