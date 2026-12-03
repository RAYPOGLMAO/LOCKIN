package com.lockin.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.lockin.exception.AuthenticationException;
import com.lockin.exception.ConflictException;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.ForbiddenException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.ApiResponse;
import com.lockin.model.User;
import com.lockin.util.Constants;
import com.lockin.util.JsonUtil;
import com.lockin.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public abstract class BaseApiServlet extends HttpServlet {

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            switch (request.getMethod().toUpperCase(Locale.ROOT)) {
                case "GET" -> doGet(request, response);
                case "POST" -> doPost(request, response);
                case "PUT" -> doPut(request, response);
                case "DELETE" -> doDelete(request, response);
                case "OPTIONS" -> response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                default -> sendError(response, 405, "Method not allowed");
            }
        } catch (Exception e) {
            if (!response.isCommitted()) {
                handleException(response, e);
            } else if (e instanceof IOException ioException) {
                throw ioException;
            } else {
                throw new ServletException(e);
            }
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        sendError(response, 405, "Method not allowed");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        sendError(response, 405, "Method not allowed");
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        sendError(response, 405, "Method not allowed");
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        sendError(response, 405, "Method not allowed");
    }

    protected <T> T parseBody(HttpServletRequest request, Class<T> type) throws IOException {
        String body = readBody(request);
        try {
            T value = JsonUtil.getMapper().readValue(body, type);
            if (value == null) {
                throw new ValidationException("Request body is required");
            }
            return value;
        } catch (JsonProcessingException e) {
            throw new ValidationException("Malformed JSON body");
        }
    }

    protected JsonNode parseBodyTree(HttpServletRequest request) throws IOException {
        String body = readBody(request);
        try {
            return JsonUtil.getMapper().readTree(body);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Malformed JSON body");
        }
    }

    protected <T> T convert(JsonNode node, Class<T> type) {
        try {
            return JsonUtil.getMapper().treeToValue(node, type);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Malformed JSON body");
        }
    }

    protected void send(HttpServletResponse response, int status, Object body) throws IOException {
        JsonUtil.writeJson(response, status, body);
    }

    protected void sendError(HttpServletResponse response, int status, String message) throws IOException {
        send(response, status, ApiResponse.error(message));
    }

    protected void handleException(HttpServletResponse response, Exception exception) throws IOException {
        if (exception instanceof ValidationException) {
            sendError(response, 400, exception.getMessage());
        } else if (exception instanceof AuthenticationException) {
            sendError(response, 401, exception.getMessage());
        } else if (exception instanceof ForbiddenException) {
            sendError(response, 403, exception.getMessage());
        } else if (exception instanceof ConflictException) {
            sendError(response, 409, exception.getMessage());
        } else if (exception instanceof NotFoundException) {
            sendError(response, 404, exception.getMessage());
        } else if (exception instanceof DataAccessException) {
            log("Database error", exception);
            sendError(response, 500, "Internal server error");
        } else {
            log("Unexpected error", exception);
            sendError(response, 500, "Internal server error");
        }
    }

    protected static User currentUser(HttpServletRequest request) {
        User user = (User) request.getAttribute(Constants.CURRENT_USER);
        if (user == null) {
            throw new AuthenticationException("Authentication required");
        }
        return user;
    }

    protected static long currentUserId(HttpServletRequest request) {
        return currentUser(request).getId();
    }

    protected static String[] pathParts(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null) {
            return new String[0];
        }
        String trimmed = path.replaceAll("^/+", "").replaceAll("/+$", "");
        return trimmed.isEmpty() ? new String[0] : trimmed.split("/");
    }

    protected static long parseId(String value) {
        try {
            long id = Long.parseLong(value);
            if (id <= 0) {
                throw new ValidationException("Invalid id");
            }
            return id;
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid id");
        }
    }

    protected static LocalDate dateParam(HttpServletRequest request, String name, LocalDate fallback) {
        String value = ValidationUtil.trimToNull(request.getParameter(name));
        if (value == null) {
            return fallback;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Invalid " + name + " date");
        }
    }

    protected static LocalDateTime dateTimeParam(HttpServletRequest request, String name) {
        String value = ValidationUtil.trimToNull(request.getParameter(name));
        if (value == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Invalid " + name + " date-time");
        }
    }

    protected static int pageParam(HttpServletRequest request) {
        return intParam(request, "page", 1, 1, Integer.MAX_VALUE);
    }

    protected static int sizeParam(HttpServletRequest request) {
        return intParam(request, "size", 20, 1, 100);
    }

    protected static int intParam(HttpServletRequest request, String name, int fallback, int min, int max) {
        String value = ValidationUtil.trimToNull(request.getParameter(name));
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < min || parsed > max) {
                throw new ValidationException(name + " must be between " + min + " and " + max);
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid " + name);
        }
    }

    private static String readBody(HttpServletRequest request) throws IOException {
        BufferedReader reader = request.getReader();
        StringBuilder body = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            if (body.length() > 0) {
                body.append('\n');
            }
            body.append(line);
        }
        if (body.toString().isBlank()) {
            throw new ValidationException("Request body is required");
        }
        return body.toString();
    }
}
