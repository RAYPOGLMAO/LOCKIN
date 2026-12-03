package com.lockin.service;

import com.lockin.dao.UserDAO;
import com.lockin.dao.impl.UserDAOImpl;
import com.lockin.exception.AuthenticationException;
import com.lockin.exception.ConflictException;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.ProfileUpdateRequest;
import com.lockin.model.User;
import com.lockin.util.PasswordUtil;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.util.Optional;
import java.util.regex.Pattern;

public class UserService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{3,30}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 128;

    private final UserDAO userDAO;

    public UserService() {
        this(new UserDAOImpl());
    }

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User register(String username, String email, String password) {
        String normalizedUsername = validateUsername(username);
        String normalizedEmail = validateEmail(email);
        validatePassword(password);

        try {
            if (userDAO.findByUsername(normalizedUsername).isPresent()) {
                throw new ConflictException("Username is already taken");
            }
            if (userDAO.findByEmail(normalizedEmail).isPresent()) {
                throw new ConflictException("Email is already registered");
            }
            return userDAO.create(new User(normalizedUsername, normalizedEmail, PasswordUtil.hash(password)));
        } catch (SQLException e) {
            throw new DataAccessException("Could not register user", e);
        }
    }

    public User authenticate(String identifier, String password) {
        String normalizedIdentifier = ValidationUtil.trimToNull(identifier);
        if (normalizedIdentifier == null || password == null || password.isBlank()) {
            throw new AuthenticationException("Invalid username or password");
        }

        try {
            Optional<User> found = userDAO.findByUsername(normalizedIdentifier);
            if (found.isEmpty()) {
                found = userDAO.findByEmail(normalizedIdentifier);
            }
            if (found.isEmpty() || !PasswordUtil.verify(password, found.get().getPasswordHash())) {
                throw new AuthenticationException("Invalid username or password");
            }
            return found.get();
        } catch (SQLException e) {
            throw new DataAccessException("Could not log in", e);
        }
    }

    public User getById(long userId) {
        try {
            return userDAO.findById(userId)
                    .orElseThrow(() -> new NotFoundException("User not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not load user", e);
        }
    }

    public Optional<User> findById(long userId) {
        try {
            return userDAO.findById(userId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load user", e);
        }
    }

    public User updateProfile(long userId, ProfileUpdateRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }

        User user = getById(userId);
        boolean changed = false;

        if (request.username() != null) {
            String username = validateUsername(request.username());
            if (!username.equals(user.getUsername())) {
                try {
                    if (userDAO.findByUsername(username).isPresent()) {
                        throw new ConflictException("Username is already taken");
                    }
                } catch (SQLException e) {
                    throw new DataAccessException("Could not update profile", e);
                }
                user.setUsername(username);
                changed = true;
            }
        }

        if (request.email() != null) {
            String email = validateEmail(request.email());
            if (!email.equals(user.getEmail())) {
                try {
                    if (userDAO.findByEmail(email).isPresent()) {
                        throw new ConflictException("Email is already registered");
                    }
                } catch (SQLException e) {
                    throw new DataAccessException("Could not update profile", e);
                }
                user.setEmail(email);
                changed = true;
            }
        }

        String newPassword = ValidationUtil.trimToNull(request.newPassword());
        if (newPassword != null) {
            if (request.currentPassword() == null || request.currentPassword().isBlank()) {
                throw new ValidationException("Current password is required to set a new password");
            }
            if (!PasswordUtil.verify(request.currentPassword(), user.getPasswordHash())) {
                throw new AuthenticationException("Current password is incorrect");
            }
            validatePassword(newPassword);
            user.setPasswordHash(PasswordUtil.hash(newPassword));
            changed = true;
        }

        if (!changed) {
            throw new ValidationException("No profile changes were provided");
        }

        try {
            if (!userDAO.updateProfile(user.getId(), user.getUsername(), user.getEmail())) {
                throw new NotFoundException("User not found");
            }
            if (newPassword != null) {
                userDAO.updatePassword(user.getId(), user.getPasswordHash());
            }
            return getById(userId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update profile", e);
        }
    }

    private static String validateUsername(String username) {
        String normalized = ValidationUtil.trimToNull(username);
        if (normalized == null || !USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new ValidationException("Username must be 3-30 letters, digits or underscores");
        }
        return normalized;
    }

    private static String validateEmail(String email) {
        String normalized = ValidationUtil.trimToNull(email);
        if (normalized == null || normalized.length() > 120 || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new ValidationException("A valid email address is required");
        }
        return normalized;
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (password.length() > MAX_PASSWORD_LENGTH) {
            throw new ValidationException("Password must be at most " + MAX_PASSWORD_LENGTH + " characters");
        }
    }
}
