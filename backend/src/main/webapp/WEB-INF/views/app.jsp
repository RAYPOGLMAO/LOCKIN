<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.lockin.model.User" %>
<%@ page import="com.lockin.util.HtmlUtil" %>
<%
    User shellUser = (User) request.getAttribute("user");
    String shellUsername = shellUser == null || shellUser.getUsername() == null ? "Member" : shellUser.getUsername();
    String shellEmail = shellUser == null || shellUser.getEmail() == null ? "" : shellUser.getEmail();
    String shellInitial = shellUsername.isBlank() ? "L" : shellUsername.substring(0, 1).toUpperCase();
    String shellCsrf = (String) request.getAttribute("csrfToken");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="theme-color" content="#132019">
    <meta name="lockin-context" content="${pageContext.request.contextPath}">
    <meta name="lockin-csrf" content="<%= HtmlUtil.escape(shellCsrf == null ? "" : shellCsrf) %>">
    <meta name="lockin-user" content="<%= HtmlUtil.escape(shellUsername) %>">
    <title>Dashboard &middot; LOCKIN</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/favicon.svg">
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Fraunces:opsz,wght@9..144,400..700&amp;family=Manrope:wght@400..800&amp;display=swap">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/tokens.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/base.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/layout.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/components.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/pages.css">
</head>
<body>
<a class="lk-skip-link" href="#app-main">Skip to content</a>

<svg class="lk-sprite" xmlns="http://www.w3.org/2000/svg" aria-hidden="true" focusable="false">
    <symbol id="i-brand" viewBox="0 0 24 24"><rect x="3.5" y="3.5" width="17" height="17" rx="5"/><path d="m8 12.1 2.8 2.9 5.4-6"/></symbol>
    <symbol id="i-home" viewBox="0 0 24 24"><path d="M3.5 10.5 12 3.5l8.5 7"/><path d="M5.5 9.5V20h13V9.5"/><path d="M9.5 20v-5.5h5V20"/></symbol>
    <symbol id="i-habits" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="m8.2 12.2 2.5 2.6 5.2-5.4"/></symbol>
    <symbol id="i-goals" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5"/><circle cx="12" cy="12" r="1.2"/></symbol>
    <symbol id="i-programs" viewBox="0 0 24 24"><path d="m12 3 9 5-9 5-9-5 9-5Z"/><path d="m3 12 9 5 9-5"/><path d="m3 16 9 5 9-5"/></symbol>
    <symbol id="i-restrictions" viewBox="0 0 24 24"><path d="M12 3.5 20 6v5.2c0 4.6-3.3 7.6-8 9.3-4.7-1.7-8-4.7-8-9.3V6l8-2.5Z"/><path d="m8.6 12 2.3 2.4 4.5-4.8"/></symbol>
    <symbol id="i-focus" viewBox="0 0 24 24"><circle cx="12" cy="13" r="8"/><path d="M9 2h6"/><path d="M12 5v1.5"/><path d="m12 13 3-2"/></symbol>
    <symbol id="i-usage" viewBox="0 0 24 24"><path d="M5 20V10"/><path d="M12 20V4"/><path d="M19 20v-7"/><path d="M3 20h18"/></symbol>
    <symbol id="i-analytics" viewBox="0 0 24 24"><path d="m3 17 6-6 4 4 7-8"/><path d="M15 7h5v5"/></symbol>
    <symbol id="i-journal" viewBox="0 0 24 24"><path d="M3 5.5A3.5 3.5 0 0 1 6.5 2H12v18H6.5A3.5 3.5 0 0 0 3 23V5.5Z"/><path d="M21 5.5A3.5 3.5 0 0 0 17.5 2H12v18h5.5A3.5 3.5 0 0 1 21 23V5.5Z"/></symbol>
    <symbol id="i-notifications" viewBox="0 0 24 24"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/><path d="M10 21h4"/></symbol>
    <symbol id="i-settings" viewBox="0 0 24 24"><path d="M4 6h9"/><path d="M17 6h3"/><circle cx="15" cy="6" r="2"/><path d="M4 12h3"/><path d="M11 12h9"/><circle cx="9" cy="12" r="2"/><path d="M4 18h11"/><path d="M19 18h1"/><circle cx="17" cy="18" r="2"/></symbol>
    <symbol id="i-logout" viewBox="0 0 24 24"><path d="M10 4H5a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h5"/><path d="m15 8 4 4-4 4"/><path d="M19 12H9"/></symbol>
    <symbol id="i-plus" viewBox="0 0 24 24"><path d="M12 5v14"/><path d="M5 12h14"/></symbol>
    <symbol id="i-chevron-down" viewBox="0 0 24 24"><path d="m6 9 6 6 6-6"/></symbol>
    <symbol id="i-calendar" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="16" rx="3"/><path d="M8 3v4"/><path d="M16 3v4"/><path d="M3 10h18"/></symbol>
    <symbol id="i-clock" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></symbol>
    <symbol id="i-menu" viewBox="0 0 24 24"><path d="M4 7h16"/><path d="M4 12h16"/><path d="M4 17h16"/></symbol>
    <symbol id="i-x" viewBox="0 0 24 24"><path d="m6 6 12 12"/><path d="m18 6-12 12"/></symbol>
    <symbol id="i-arrow-right" viewBox="0 0 24 24"><path d="M4 12h16"/><path d="m14 6 6 6-6 6"/></symbol>
    <symbol id="i-check" viewBox="0 0 24 24"><path d="m5 12.5 4.2 4.3L19 6.8"/></symbol>
    <symbol id="i-alert" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 7v6"/><path d="M12 17h.01"/></symbol>
    <symbol id="i-info" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 11v6"/><path d="M12 7h.01"/></symbol>
    <symbol id="i-more" viewBox="0 0 24 24"><path d="M5 12h.01"/><path d="M12 12h.01"/><path d="M19 12h.01"/></symbol>
    <symbol id="i-search" viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/></symbol>
    <symbol id="i-flame" viewBox="0 0 24 24"><path d="M12 3s5 4 5 9a5 5 0 0 1-10 0c0-2 1-3 2-4 0 2 1 3 2 3 0-3 1-6 1-8Z"/></symbol>
    <symbol id="i-repeat" viewBox="0 0 24 24"><path d="m17 2 4 4-4 4"/><path d="M3 11V9a3 3 0 0 1 3-3h15"/><path d="m7 22-4-4 4-4"/><path d="M21 13v2a3 3 0 0 1-3 3H3"/></symbol>
    <symbol id="i-play" viewBox="0 0 24 24"><path d="m8 5 11 7-11 7V5Z"/></symbol>
    <symbol id="i-pause" viewBox="0 0 24 24"><path d="M9 5v14"/><path d="M15 5v14"/></symbol>
    <symbol id="i-edit" viewBox="0 0 24 24"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5Z"/></symbol>
    <symbol id="i-trash" viewBox="0 0 24 24"><path d="M4 7h16"/><path d="M9 3h6l1 4H8l1-4Z"/><path d="m6 7 1 14h10l1-14"/><path d="M10 11v6"/><path d="M14 11v6"/></symbol>
</svg>

<div class="lk-shell" id="app-shell">
    <aside class="lk-sidebar" id="app-sidebar" aria-label="Workspace navigation">
        <div class="lk-sidebar__head">
            <a class="lk-brand" href="${pageContext.request.contextPath}/app/dashboard" data-link aria-label="LOCKIN dashboard">
                <span class="lk-brand__mark"><svg class="lk-icon" aria-hidden="true"><use href="#i-brand"></use></svg></span>
                <span class="lk-brand__text">
                    <span class="lk-brand__name">LOCKIN</span>
                    <span class="lk-brand__descriptor">Discipline workspace</span>
                </span>
            </a>
            <button class="lk-sidebar__close" type="button" data-action="close-sidebar" aria-label="Close navigation">
                <svg class="lk-icon" aria-hidden="true"><use href="#i-x"></use></svg>
            </button>
        </div>

        <nav class="lk-nav" aria-label="Main">
            <div class="lk-nav__group">
                <p class="lk-nav__label">Today</p>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/dashboard" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-home"></use></svg>
                    <span>Dashboard</span>
                </a>
            </div>
            <div class="lk-nav__group">
                <p class="lk-nav__label">Practice</p>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/habits" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-habits"></use></svg>
                    <span>Habits</span>
                </a>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/focus" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-focus"></use></svg>
                    <span>Focus</span>
                </a>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/journal" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-journal"></use></svg>
                    <span>Journal</span>
                </a>
            </div>
            <div class="lk-nav__group">
                <p class="lk-nav__label">Plan</p>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/goals" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-goals"></use></svg>
                    <span>Goals</span>
                </a>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/programs" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-programs"></use></svg>
                    <span>Programs</span>
                </a>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/restrictions" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-restrictions"></use></svg>
                    <span>Restrictions</span>
                </a>
            </div>
            <div class="lk-nav__group">
                <p class="lk-nav__label">Insights</p>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/analytics" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-analytics"></use></svg>
                    <span>Analytics</span>
                </a>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/usage" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-usage"></use></svg>
                    <span>Usage</span>
                </a>
            </div>
            <div class="lk-nav__group">
                <p class="lk-nav__label">Account</p>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/notifications" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-notifications"></use></svg>
                    <span>Notifications</span>
                </a>
                <a class="lk-nav__link" href="${pageContext.request.contextPath}/app/settings" data-link>
                    <svg class="lk-icon lk-nav__icon" aria-hidden="true"><use href="#i-settings"></use></svg>
                    <span>Settings</span>
                </a>
            </div>
        </nav>

        <div class="lk-sidebar__foot">
            <span class="lk-sidebar__foot-dot"></span>
            <span>Private by default</span>
        </div>
    </aside>

    <button class="lk-backdrop" id="sidebar-backdrop" type="button" data-action="close-sidebar" aria-label="Close navigation" hidden></button>

    <div class="lk-frame" id="app-frame">
        <header class="lk-header">
            <button class="lk-btn lk-btn--ghost lk-btn--icon lk-header__menu" type="button" data-action="open-sidebar" aria-label="Open navigation" aria-controls="app-sidebar" aria-expanded="false">
                <svg class="lk-icon" aria-hidden="true"><use href="#i-menu"></use></svg>
            </button>

            <div class="lk-header__context">
                <span class="lk-header__eyebrow">LOCKIN</span>
                <p class="lk-header__title" data-page-section>Overview</p>
            </div>

            <div class="lk-header__actions">
                <span class="lk-header__date" id="today-label"></span>

                <div class="lk-popover">
                    <button class="lk-btn lk-btn--primary lk-header__quick-add" type="button" data-menu-button="quick-menu" aria-expanded="false" aria-controls="quick-menu" aria-label="Quick add">
                        <svg class="lk-icon" aria-hidden="true"><use href="#i-plus"></use></svg>
                        <span class="lk-quick-add__label">Quick add</span>
                    </button>
                    <div class="lk-menu" id="quick-menu" data-menu hidden>
                        <p class="lk-menu__label">Create</p>
                        <a class="lk-menu__item" href="${pageContext.request.contextPath}/app/habits?new=1" data-link>
                            <svg class="lk-icon" aria-hidden="true"><use href="#i-habits"></use></svg>
                            <span>New habit</span>
                        </a>
                        <a class="lk-menu__item" href="${pageContext.request.contextPath}/app/goals?new=1" data-link>
                            <svg class="lk-icon" aria-hidden="true"><use href="#i-goals"></use></svg>
                            <span>New goal</span>
                        </a>
                        <a class="lk-menu__item" href="${pageContext.request.contextPath}/app/journal?new=1" data-link>
                            <svg class="lk-icon" aria-hidden="true"><use href="#i-journal"></use></svg>
                            <span>New journal entry</span>
                        </a>
                        <div class="lk-menu__divider"></div>
                        <a class="lk-menu__item" href="${pageContext.request.contextPath}/app/focus?start=1" data-link>
                            <svg class="lk-icon" aria-hidden="true"><use href="#i-play"></use></svg>
                            <span>Start a focus session</span>
                        </a>
                    </div>
                </div>

                <a class="lk-btn lk-btn--ghost lk-btn--icon" href="${pageContext.request.contextPath}/app/notifications" data-link aria-label="Notifications">
                    <svg class="lk-icon" aria-hidden="true"><use href="#i-notifications"></use></svg>
                </a>

                <span class="lk-header__divider" aria-hidden="true"></span>

                <div class="lk-popover">
                    <button class="lk-profile-button" type="button" data-menu-button="profile-menu" aria-expanded="false" aria-controls="profile-menu" aria-label="Open account menu">
                        <span class="lk-avatar"><%= HtmlUtil.escape(shellInitial) %></span>
                        <span class="lk-profile-button__name"><%= HtmlUtil.escape(shellUsername) %></span>
                        <svg class="lk-icon" aria-hidden="true"><use href="#i-chevron-down"></use></svg>
                    </button>
                    <div class="lk-menu lk-menu--wide" id="profile-menu" data-menu hidden>
                        <div class="lk-menu__label">
                            Signed in as<br>
                            <strong><%= HtmlUtil.escape(shellEmail) %></strong>
                        </div>
                        <div class="lk-menu__divider"></div>
                        <a class="lk-menu__item" href="${pageContext.request.contextPath}/app/settings" data-link>
                            <svg class="lk-icon" aria-hidden="true"><use href="#i-settings"></use></svg>
                            <span>Account settings</span>
                        </a>
                        <a class="lk-menu__item" href="${pageContext.request.contextPath}/dashboard">
                            <svg class="lk-icon" aria-hidden="true"><use href="#i-home"></use></svg>
                            <span>Classic dashboard</span>
                        </a>
                        <div class="lk-menu__divider"></div>
                        <form method="post" action="${pageContext.request.contextPath}/logout">
                            <button class="lk-menu__item lk-menu__item--danger" type="submit">
                                <svg class="lk-icon" aria-hidden="true"><use href="#i-logout"></use></svg>
                                <span>Sign out</span>
                            </button>
                        </form>
                    </div>
                </div>
            </div>
        </header>

        <main class="lk-main" id="app-main">
            <div class="lk-view" id="app-view" role="region" aria-label="Workspace content" aria-live="polite" tabindex="-1"></div>
            <noscript>
                <div class="lk-card">
                    <div class="lk-card__body">
                        <p class="lk-card__title">JavaScript is required</p>
                        <p class="lk-card__description">Enable JavaScript to use the LOCKIN workspace.</p>
                    </div>
                </div>
            </noscript>
        </main>
    </div>

    <nav class="lk-mobile-nav" aria-label="Primary">
        <a class="lk-mobile-nav__link" href="${pageContext.request.contextPath}/app/dashboard" data-link>
            <svg class="lk-icon" aria-hidden="true"><use href="#i-home"></use></svg>
            <span>Today</span>
        </a>
        <a class="lk-mobile-nav__link" href="${pageContext.request.contextPath}/app/habits" data-link>
            <svg class="lk-icon" aria-hidden="true"><use href="#i-habits"></use></svg>
            <span>Habits</span>
        </a>
        <a class="lk-mobile-nav__link" href="${pageContext.request.contextPath}/app/focus" data-link>
            <svg class="lk-icon" aria-hidden="true"><use href="#i-focus"></use></svg>
            <span>Focus</span>
        </a>
        <button class="lk-mobile-nav__link" type="button" data-action="open-sidebar" aria-label="More navigation" aria-controls="app-sidebar" aria-expanded="false">
            <svg class="lk-icon" aria-hidden="true"><use href="#i-more"></use></svg>
            <span>More</span>
        </button>
    </nav>
</div>

<div class="lk-toast-region" id="toast-region" role="status" aria-live="polite" aria-atomic="false"></div>

<script type="module" src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
