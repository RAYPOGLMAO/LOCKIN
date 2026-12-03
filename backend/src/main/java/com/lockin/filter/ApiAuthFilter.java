package com.lockin.filter;

import com.lockin.exception.AuthenticationException;
import com.lockin.exception.DataAccessException;
import com.lockin.model.ApiResponse;
import com.lockin.model.User;
import com.lockin.service.UserService;
import com.lockin.util.Constants;
import com.lockin.util.JsonUtil;
import com.lockin.util.JwtUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Locale;
import java.util.Optional;

public class ApiAuthFilter implements Filter {

    private final UserService userService = new UserService();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String path = httpRequest.getRequestURI().substring(httpRequest.getContextPath().length());
        if (path.equals("/api/auth") || path.startsWith("/api/auth/")) {
            chain.doFilter(request, response);
            return;
        }

        String header = httpRequest.getHeader("Authorization");
        String token = (header != null && header.startsWith("Bearer ")) ? header.substring(7).trim() : null;
        if (token != null && !token.isEmpty()) {
            authenticateBearer(httpRequest, httpResponse, chain, token);
            return;
        }

        HttpSession session = httpRequest.getSession(false);
        User sessionUser = session == null ? null : (User) session.getAttribute(Constants.SESSION_USER);
        if (sessionUser == null) {
            JsonUtil.writeJson(httpResponse, 401, ApiResponse.error("Authentication required"));
            return;
        }

        String method = httpRequest.getMethod().toUpperCase(Locale.ROOT);
        if (!method.equals("GET") && !method.equals("HEAD") && !method.equals("OPTIONS")) {
            String expected = (String) session.getAttribute(Constants.CSRF_TOKEN);
            String actual = httpRequest.getHeader(Constants.CSRF_HEADER);
            if (expected == null || actual == null || !expected.equals(actual)) {
                JsonUtil.writeJson(httpResponse, 403, ApiResponse.error("Invalid or missing CSRF token"));
                return;
            }
        }

        httpRequest.setAttribute(Constants.CURRENT_USER, sessionUser);
        chain.doFilter(request, response);
    }

    private void authenticateBearer(HttpServletRequest httpRequest, HttpServletResponse httpResponse,
                                    FilterChain chain, String token) throws IOException, ServletException {
        try {
            long userId = JwtUtil.parseUserId(token);
            Optional<User> user = userService.findById(userId);
            if (user.isEmpty()) {
                JsonUtil.writeJson(httpResponse, 401, ApiResponse.error("Invalid or expired token"));
                return;
            }
            httpRequest.setAttribute(Constants.CURRENT_USER, user.get());
            chain.doFilter(httpRequest, httpResponse);
        } catch (AuthenticationException e) {
            JsonUtil.writeJson(httpResponse, 401, ApiResponse.error(e.getMessage()));
        } catch (DataAccessException e) {
            httpRequest.getServletContext().log("Database error while authenticating request", e);
            JsonUtil.writeJson(httpResponse, 500, ApiResponse.error("Internal server error"));
        } catch (RuntimeException e) {
            httpRequest.getServletContext().log("Unexpected error while authenticating request", e);
            JsonUtil.writeJson(httpResponse, 500, ApiResponse.error("Internal server error"));
        }
    }
}
