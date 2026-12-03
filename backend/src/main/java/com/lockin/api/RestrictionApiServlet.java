package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.BlockRule;
import com.lockin.model.RestrictionRequest;
import com.lockin.service.RestrictionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

public class RestrictionApiServlet extends BaseApiServlet {

    private final RestrictionService restrictionService = new RestrictionService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length == 0) {
            List<BlockRule> rules = restrictionService.list(userId);
            send(response, 200, ApiResponse.ok(rules));
        } else if (parts.length == 1) {
            send(response, 200, ApiResponse.ok(restrictionService.get(userId, parseId(parts[0]))));
        } else if (parts.length == 2 && "schedules".equals(parts[1])) {
            send(response, 200, ApiResponse.ok(
                    restrictionService.get(userId, parseId(parts[0])).getSchedules()));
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
        RestrictionRequest body = parseBody(request, RestrictionRequest.class);
        send(response, 201, ApiResponse.ok("Restriction rule created",
                restrictionService.create(userId, body)));
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        RestrictionRequest body = parseBody(request, RestrictionRequest.class);
        send(response, 200, ApiResponse.ok("Restriction rule updated",
                restrictionService.update(userId, parseId(parts[0]), body)));
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        restrictionService.delete(userId, parseId(parts[0]));
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
