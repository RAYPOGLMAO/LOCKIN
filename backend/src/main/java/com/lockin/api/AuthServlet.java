package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.AuthRequest;
import com.lockin.model.AuthResponse;
import com.lockin.model.PublicUser;
import com.lockin.model.RefreshRequest;
import com.lockin.model.User;
import com.lockin.service.AuthService;
import com.lockin.service.UserService;
import com.lockin.util.ValidationUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class AuthServlet extends BaseApiServlet {

    private final UserService userService = new UserService();
    private final AuthService authService = new AuthService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }

        switch (parts[0]) {
            case "register" -> {
                AuthRequest body = parseBody(request, AuthRequest.class);
                User user = userService.register(body.username(), body.email(), body.password());
                send(response, 201, ApiResponse.ok("Account created", PublicUser.from(user)));
            }
            case "login" -> {
                AuthRequest body = parseBody(request, AuthRequest.class);
                String identifier = ValidationUtil.trimToNull(body.username());
                if (identifier == null) {
                    identifier = ValidationUtil.trimToNull(body.email());
                }
                AuthResponse auth = authService.login(identifier, body.password());
                send(response, 200, ApiResponse.ok(auth));
            }
            case "refresh" -> {
                RefreshRequest body = parseBody(request, RefreshRequest.class);
                send(response, 200, ApiResponse.ok(authService.refresh(body.refreshToken())));
            }
            case "logout" -> {
                RefreshRequest body = parseBody(request, RefreshRequest.class);
                authService.logout(body.refreshToken());
                response.setStatus(HttpServletResponse.SC_NO_CONTENT);
            }
            default -> sendError(response, 404, "Unknown endpoint");
        }
    }
}
