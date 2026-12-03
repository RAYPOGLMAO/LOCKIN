package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.FocusRequest;
import com.lockin.model.FocusSession;
import com.lockin.model.FocusStatistics;
import com.lockin.service.FocusService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

public class FocusApiServlet extends BaseApiServlet {

    private final FocusService focusService = new FocusService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 0) {
            LocalDateTime from = dateTimeParam(request, "from");
            LocalDateTime to = dateTimeParam(request, "to");
            List<FocusSession> sessions = focusService.list(userId, from, to);
            send(response, 200, ApiResponse.ok(sessions));
            return;
        }
        if (parts.length == 1 && "statistics".equals(parts[0])) {
            FocusStatistics statistics = focusService.statistics(userId);
            send(response, 200, ApiResponse.ok(statistics));
            return;
        }
        if (parts.length == 1) {
            send(response, 200, ApiResponse.ok(focusService.get(userId, parseId(parts[0]))));
            return;
        }
        sendError(response, 404, "Unknown endpoint");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        if (pathParts(request).length != 0) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        FocusRequest body = parseBody(request, FocusRequest.class);
        send(response, 201, ApiResponse.ok("Focus session created", focusService.create(userId, body)));
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        FocusRequest body = parseBody(request, FocusRequest.class);
        send(response, 200, ApiResponse.ok("Focus session updated",
                focusService.update(userId, parseId(parts[0]), body)));
    }
}
