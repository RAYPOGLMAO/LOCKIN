<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.lockin.util.HtmlUtil" %>
<%
    String error = (String) request.getAttribute("error");
    String notice = (String) session.getAttribute("notice");
    if (notice != null) {
        session.removeAttribute("notice");
    }
    String username = (String) request.getAttribute("username");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="theme-color" content="#132019">
    <title>Sign in &middot; LOCKIN</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/favicon.svg">
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Fraunces:opsz,wght@9..144,400..700&amp;family=Manrope:wght@400..800&amp;display=swap">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/tokens.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/base.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/components.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/auth.css">
</head>
<body class="lk-auth-page">
<main class="lk-auth">
    <section class="lk-auth__story" aria-label="About LOCKIN">
        <div class="lk-auth__story-top">
            <a class="lk-auth__brand" href="${pageContext.request.contextPath}/login" aria-label="LOCKIN sign in">
                <span class="lk-auth__mark">
                    <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3.5" y="3.5" width="17" height="17" rx="5"/><path d="m8 12.1 2.8 2.9 5.4-6"/></svg>
                </span>
                <span class="lk-auth__brand-text">
                    <span class="lk-auth__brand-name">LOCKIN</span>
                    <span class="lk-auth__brand-descriptor">Discipline workspace</span>
                </span>
            </a>
            <p class="lk-auth__edition">Private workspace</p>
        </div>

        <div class="lk-auth__story-body">
            <p class="lk-auth__kicker">Built for the long game</p>
            <h1>Keep the promise you made to yourself.</h1>
            <p class="lk-auth__lede">
                A quiet system for habits, focus, and honest reflection. No noise. No performance.
                Just the work, kept daily.
            </p>
            <ul class="lk-auth__principles">
                <li>
                    <span class="lk-auth__principle-number">01</span>
                    <div>
                        <strong>Practice over intensity</strong>
                        <p>Small actions, repeated with care.</p>
                    </div>
                </li>
                <li>
                    <span class="lk-auth__principle-number">02</span>
                    <div>
                        <strong>Attention with direction</strong>
                        <p>Protect the hours that move you forward.</p>
                    </div>
                </li>
                <li>
                    <span class="lk-auth__principle-number">03</span>
                    <div>
                        <strong>An honest record</strong>
                        <p>See the pattern, not just the score.</p>
                    </div>
                </li>
            </ul>
        </div>

        <div class="lk-auth__story-foot">
            <span>LOCKIN</span>
            <span>Private by default</span>
        </div>
    </section>

    <section class="lk-auth__panel" aria-labelledby="auth-title">
        <div class="lk-auth__panel-inner">
            <header class="lk-auth__head">
                <p class="lk-auth__eyebrow">Welcome back</p>
                <h2 id="auth-title">Sign in to your workspace</h2>
                <p>Pick up where you left off. Your next kept promise is waiting.</p>
            </header>

            <% if (error != null) { %>
            <div class="lk-auth__alert lk-auth__alert--error" role="alert">
                <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7v6"/><path d="M12 17h.01"/></svg>
                <span><%= HtmlUtil.escape(error) %></span>
            </div>
            <% } %>
            <% if (notice != null) { %>
            <div class="lk-auth__alert lk-auth__alert--success" role="status">
                <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="m8.2 12.2 2.5 2.6 5.2-5.4"/></svg>
                <span><%= HtmlUtil.escape(notice) %></span>
            </div>
            <% } %>

            <form class="lk-auth__form" method="post" action="${pageContext.request.contextPath}/login" data-auth-form>
                <div class="lk-field">
                    <label class="lk-field__label" for="username">Username or email</label>
                    <input class="lk-input" id="username" name="username" value="<%= HtmlUtil.escape(username) %>" autocomplete="username" autofocus required>
                </div>

                <div class="lk-field">
                    <label class="lk-field__label" for="password">Password</label>
                    <div class="lk-auth__password">
                        <input class="lk-input" id="password" type="password" name="password" autocomplete="current-password" maxlength="128" required>
                        <button class="lk-auth__reveal" type="button" data-password-toggle="password" aria-controls="password" aria-pressed="false">Show</button>
                    </div>
                </div>

                <button class="lk-btn lk-btn--primary lk-btn--lg lk-btn--block lk-auth__submit" type="submit" data-submit-label="Signing in...">
                    Sign in
                </button>
            </form>

            <p class="lk-auth__switch">
                New here? <a href="${pageContext.request.contextPath}/register">Create an account</a>
            </p>
            <p class="lk-auth__security">
                <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="10" width="14" height="10" rx="3"/><path d="M8.5 10V7.5a3.5 3.5 0 0 1 7 0V10"/></svg>
                Your workspace stays private to this browser.
            </p>
        </div>
    </section>
</main>
<script type="module" src="${pageContext.request.contextPath}/js/auth.js"></script>
</body>
</html>
