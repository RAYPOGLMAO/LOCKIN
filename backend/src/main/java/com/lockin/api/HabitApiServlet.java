package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.Habit;
import com.lockin.model.HabitLog;
import com.lockin.model.HabitLogRequest;
import com.lockin.model.HabitRequest;
import com.lockin.service.HabitLogService;
import com.lockin.service.HabitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

public class HabitApiServlet extends BaseApiServlet {

    private final HabitService habitService = new HabitService();
    private final HabitLogService habitLogService = new HabitLogService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 0) {
            List<Habit> habits = habitService.list(userId);
            send(response, 200, ApiResponse.ok(habits));
            return;
        }
        if (parts.length == 1) {
            send(response, 200, ApiResponse.ok(habitService.get(userId, parseId(parts[0]))));
            return;
        }
        if (parts.length == 2) {
            long habitId = parseId(parts[0]);
            if ("logs".equals(parts[1])) {
                LocalDate from = dateParam(request, "from", null);
                LocalDate to = dateParam(request, "to", null);
                send(response, 200, ApiResponse.ok(habitLogService.list(userId, habitId, from, to)));
                return;
            }
            if ("statistics".equals(parts[1])) {
                send(response, 200, ApiResponse.ok(habitLogService.statistics(userId, habitId)));
                return;
            }
        }
        sendError(response, 404, "Unknown endpoint");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 0) {
            HabitRequest body = parseBody(request, HabitRequest.class);
            Habit habit = habitService.create(userId, body);
            send(response, 201, ApiResponse.ok("Habit created", habit));
            return;
        }
        if (parts.length == 2 && "logs".equals(parts[1])) {
            HabitLogRequest body = parseBody(request, HabitLogRequest.class);
            HabitLog log = habitLogService.record(userId, parseId(parts[0]), body);
            send(response, 201, ApiResponse.ok("Habit log saved", log));
            return;
        }
        sendError(response, 404, "Unknown endpoint");
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        HabitRequest body = parseBody(request, HabitRequest.class);
        Habit habit = habitService.update(userId, parseId(parts[0]), body);
        send(response, 200, ApiResponse.ok("Habit updated", habit));
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        habitService.delete(userId, parseId(parts[0]));
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
