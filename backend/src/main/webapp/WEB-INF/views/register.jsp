<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.lockin.util.HtmlUtil" %>
<%
    String error = (String) request.getAttribute("error");
    String username = (String) request.getAttribute("username");
    String email = (String) request.getAttribute("email");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="theme-color" content="#132019">
    <title>Create account &middot; LOCKIN</title>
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
            <p class="lk-auth__kicker">Start where you are</p>
            <h1>Begin with one promise kept.</h1>
            <p class="lk-auth__lede">
                Create a private place for the work that matters. Track the practice, protect your attention,
                and keep a record you can trust.
            </p>
            <ul class="lk-auth__principles">
                <li>
                    <span class="lk-auth__principle-number">01</span>
                    <div>
                        <strong>Build a daily rhythm</strong>
                        <p>Habits that stay visible and honest.</p>
                    </div>
                </li>
                <li>
                    <span class="lk-auth__principle-number">02</span>
                    <div>
                        <strong>Protect deep attention</strong>
                        <p>Focus sessions with a clear beginning and end.</p>
                    </div>
                </li>
                <li>
                    <span class="lk-auth__principle-number">03</span>
                    <div>
                        <strong>Keep the whole picture</strong>
                        <p>Goals, programs, usage, and reflection in one place.</p>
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
                <p class="lk-auth__eyebrow">Begin here</p>
                <h2 id="auth-title">Create your workspace</h2>
                <p>Set up a private account and start with one promise kept.</p>
            </header>

            <% if (error != null) { %>
            <div class="lk-auth__alert lk-auth__alert--error" role="alert">
                <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7v6"/><path d="M12 17h.01"/></svg>
                <span><%= HtmlUtil.escape(error) %></span>
            </div>
            <% } %>

            <form class="lk-auth__form" method="post" action="${pageContext.request.contextPath}/register" data-auth-form>
                <div class="lk-field">
                    <label class="lk-field__label" for="username">Username</label>
                    <input class="lk-input" id="username" name="username" value="<%= HtmlUtil.escape(username) %>" autocomplete="username" aria-describedby="username-hint" minlength="3" maxlength="30" autofocus required>
                    <p class="lk-field__hint" id="username-hint">3–30 letters, digits, or underscores.</p>
                </div>

                <div class="lk-field">
                    <label class="lk-field__label" for="email">Email</label>
                    <input class="lk-input" id="email" type="email" name="email" value="<%= HtmlUtil.escape(email) %>" autocomplete="email" maxlength="120" required>
                </div>

                <div class="lk-field">
                    <label class="lk-field__label" for="password">Password</label>
                    <div class="lk-auth__password">
                        <input class="lk-input" id="password" type="password" name="password" autocomplete="new-password" aria-describedby="password-hint" minlength="8" maxlength="128" required>
                        <button class="lk-auth__reveal" type="button" data-password-toggle="password" aria-controls="password" aria-pressed="false">Show</button>
                    </div>
                    <p class="lk-field__hint" id="password-hint">Use at least 8 characters.</p>
                </div>

                <button class="lk-btn lk-btn--primary lk-btn--lg lk-btn--block lk-auth__submit" type="submit" data-submit-label="Creating account...">
                    Create account
                </button>
            </form>

            <p class="lk-auth__switch">
                Already have an account? <a href="${pageContext.request.contextPath}/login">Sign in</a>
            </p>
            <p class="lk-auth__security">
                <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="10" width="14" height="10" rx="3"/><path d="M8.5 10V7.5a3.5 3.5 0 0 1 7 0V10"/></svg>
                Your account is yours. No feed, no audience.
            </p>
        </div>
    </section>
</main>
<script type="module" src="${pageContext.request.contextPath}/js/auth.js"></script>
</body>
</html>
