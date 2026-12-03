package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.NotificationPreferenceRequest;
import com.lockin.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class NotificationApiServlet extends BaseApiServlet {

    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 1 && "preferences".equals(parts[0])) {
            send(response, 200, ApiResponse.ok(notificationService.getPreferences(userId)));
            return;
        }
        if (parts.length == 0) {
            send(response, 200, ApiResponse.ok(notificationService.list(userId)));
            return;
        }
        sendError(response, 404, "Unknown endpoint");
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1 || !"preferences".equals(parts[0])) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        NotificationPreferenceRequest body = parseBody(request, NotificationPreferenceRequest.class);
        send(response, 200, ApiResponse.ok("Preferences updated",
                notificationService.updatePreferences(userId, body)));
    }
}
