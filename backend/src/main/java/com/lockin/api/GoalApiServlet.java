package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.Goal;
import com.lockin.model.GoalRequest;
import com.lockin.service.GoalService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

public class GoalApiServlet extends BaseApiServlet {

    private final GoalService goalService = new GoalService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length == 0) {
            List<Goal> goals = goalService.list(userId);
            send(response, 200, ApiResponse.ok(goals));
        } else if (parts.length == 1) {
            send(response, 200, ApiResponse.ok(goalService.get(userId, parseId(parts[0]))));
        } else {
            sendError(response, 404, "Unknown endpoint");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        if (pathParts(request).length != 0) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        GoalRequest body = parseBody(request, GoalRequest.class);
        send(response, 201, ApiResponse.ok("Goal created", goalService.create(userId, body)));
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        GoalRequest body = parseBody(request, GoalRequest.class);
        send(response, 200, ApiResponse.ok("Goal updated", goalService.update(userId, parseId(parts[0]), body)));
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        goalService.delete(userId, parseId(parts[0]));
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
