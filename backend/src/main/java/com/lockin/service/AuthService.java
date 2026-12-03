package com.lockin.service;

import com.lockin.config.AppConfig;
import com.lockin.dao.RefreshTokenDAO;
import com.lockin.dao.impl.RefreshTokenDAOImpl;
import com.lockin.exception.AuthenticationException;
import com.lockin.exception.DataAccessException;
import com.lockin.model.AuthResponse;
import com.lockin.model.PublicUser;
import com.lockin.model.RefreshToken;
import com.lockin.model.User;
import com.lockin.util.JwtUtil;
import com.lockin.util.TokenUtil;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDateTime;

public class AuthService {

    private final UserService userService;
    private final RefreshTokenDAO refreshTokenDAO;

    public AuthService() {
        this(new UserService(), new RefreshTokenDAOImpl());
    }

    public AuthService(UserService userService, RefreshTokenDAO refreshTokenDAO) {
        this.userService = userService;
        this.refreshTokenDAO = refreshTokenDAO;
    }

    public AuthResponse login(String identifier, String password) {
        User user = userService.authenticate(identifier, password);
        return issueTokens(user);
    }

    public AuthResponse refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new AuthenticationException("Refresh token is required");
        }

        String tokenHash = TokenUtil.sha256(rawRefreshToken);
        try {
            RefreshToken current = refreshTokenDAO.findValidByHash(tokenHash)
                    .orElseThrow(() -> new AuthenticationException("Invalid or expired refresh token"));

            String nextRawToken = TokenUtil.generateRefreshToken();
            String nextHash = TokenUtil.sha256(nextRawToken);
            LocalDateTime expiresAt = LocalDateTime.now().plusDays(AppConfig.getRefreshTokenTtlDays());
            refreshTokenDAO.rotate(current.getId(), current.getUserId(), nextHash, expiresAt);

            User user = userService.getById(current.getUserId());
            return buildResponse(user, nextRawToken);
        } catch (SQLException e) {
            throw new DataAccessException("Could not refresh session", e);
        }
    }

    public void logout(String rawRefreshToken) {
        String token = ValidationUtil.trimToNull(rawRefreshToken);
        if (token == null) {
            return;
        }
        try {
            refreshTokenDAO.findValidByHash(TokenUtil.sha256(token))
                    .ifPresent(refreshToken -> {
                        try {
                            refreshTokenDAO.revoke(refreshToken.getId());
                        } catch (SQLException e) {
                            throw new DataAccessException("Could not revoke refresh token", e);
                        }
                    });
        } catch (SQLException e) {
            throw new DataAccessException("Could not log out", e);
        }
    }

    public int logoutAll(long userId) {
        try {
            return refreshTokenDAO.revokeAllForUser(userId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not revoke refresh tokens", e);
        }
    }

    private AuthResponse issueTokens(User user) {
        String rawRefreshToken = TokenUtil.generateRefreshToken();
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(AppConfig.getRefreshTokenTtlDays());
        try {
            refreshTokenDAO.create(user.getId(), TokenUtil.sha256(rawRefreshToken), expiresAt);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create session", e);
        }
        return buildResponse(user, rawRefreshToken);
    }

    private static AuthResponse buildResponse(User user, String rawRefreshToken) {
        String accessToken = JwtUtil.issueAccessToken(user.getId(), user.getUsername());
        return new AuthResponse(accessToken, rawRefreshToken, JwtUtil.getAccessTokenTtlSeconds(),
                PublicUser.from(user));
    }
}
