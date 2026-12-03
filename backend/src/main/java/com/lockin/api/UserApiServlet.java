package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.ProfileUpdateRequest;
import com.lockin.model.PublicUser;
import com.lockin.model.User;
import com.lockin.service.UserService;
import com.lockin.util.Constants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class UserApiServlet extends BaseApiServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String[] parts = pathParts(request);
        if (parts.length != 1 || !"me".equals(parts[0])) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        User user = userService.getById(currentUserId(request));
        send(response, 200, ApiResponse.ok(PublicUser.from(user)));
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String[] parts = pathParts(request);
        if (parts.length != 1 || !"me".equals(parts[0])) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        ProfileUpdateRequest body = parseBody(request, ProfileUpdateRequest.class);
        User user = userService.updateProfile(currentUserId(request), body);
        request.getSession().setAttribute(Constants.SESSION_USER, user);
        send(response, 200, ApiResponse.ok("Profile updated", PublicUser.from(user)));
    }
}
