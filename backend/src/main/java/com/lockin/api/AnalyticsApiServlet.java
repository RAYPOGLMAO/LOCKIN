package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.service.AnalyticsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class AnalyticsApiServlet extends BaseApiServlet {

    private final AnalyticsService analyticsService = new AnalyticsService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }

        switch (parts[0]) {
            case "dashboard" -> send(response, 200, ApiResponse.ok(analyticsService.dashboard(userId)));
            case "habits" -> send(response, 200, ApiResponse.ok(analyticsService.habitAnalytics(userId)));
            case "focus" -> send(response, 200, ApiResponse.ok(analyticsService.focusAnalytics(userId)));
            case "usage" -> send(response, 200, ApiResponse.ok(analyticsService.usageAnalytics(userId)));
            default -> sendError(response, 404, "Unknown endpoint");
        }
    }
}
