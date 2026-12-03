package com.lockin.service;

import com.lockin.dao.RefreshTokenDAO;
import com.lockin.dao.UserDAO;
import com.lockin.exception.AuthenticationException;
import com.lockin.model.AuthResponse;
import com.lockin.model.RefreshToken;
import com.lockin.model.User;
import com.lockin.util.JwtUtil;
import com.lockin.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    @Test
    void loginIssuesAccessAndRefreshTokens() throws Exception {
        UserDAO userDAO = mock(UserDAO.class);
        RefreshTokenDAO refreshTokenDAO = mock(RefreshTokenDAO.class);

        User user = new User("alice", "alice@example.com", PasswordUtil.hash("password123"));
        user.setId(7L);
        when(userDAO.findByUsername("alice")).thenReturn(Optional.of(user));
        when(refreshTokenDAO.create(eq(7L), anyString(), any(LocalDateTime.class)))
                .thenReturn(new RefreshToken());

        AuthService authService = new AuthService(new UserService(userDAO), refreshTokenDAO);
        AuthResponse response = authService.login("alice", "password123");

        assertNotNull(response.getAccessToken());
        assertNotNull(response.getRefreshToken());
        assertEquals(7L, JwtUtil.parseUserId(response.getAccessToken()));
        verify(refreshTokenDAO).create(eq(7L), anyString(), any(LocalDateTime.class));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        UserDAO userDAO = mock(UserDAO.class);
        RefreshTokenDAO refreshTokenDAO = mock(RefreshTokenDAO.class);

        User user = new User("alice", "alice@example.com", PasswordUtil.hash("password123"));
        user.setId(7L);
        when(userDAO.findByUsername("alice")).thenReturn(Optional.of(user));

        AuthService authService = new AuthService(new UserService(userDAO), refreshTokenDAO);

        assertThrows(AuthenticationException.class, () -> authService.login("alice", "wrong-password"));
    }
}
