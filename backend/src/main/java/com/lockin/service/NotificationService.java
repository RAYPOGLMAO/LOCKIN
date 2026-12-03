package com.lockin.service;

import com.lockin.dao.NotificationDAO;
import com.lockin.dao.impl.NotificationDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.ValidationException;
import com.lockin.model.Notification;
import com.lockin.model.NotificationPreference;
import com.lockin.model.NotificationPreferenceRequest;

import java.sql.SQLException;
import java.util.List;

public class NotificationService {

    private final NotificationDAO notificationDAO;

    public NotificationService() {
        this(new NotificationDAOImpl());
    }

    public NotificationService(NotificationDAO notificationDAO) {
        this.notificationDAO = notificationDAO;
    }

    public NotificationPreference getPreferences(long userId) {
        try {
            return notificationDAO.findPreferenceByUserId(userId).orElseGet(() -> {
                NotificationPreference defaults = new NotificationPreference();
                defaults.setUserId(userId);
                defaults.setHabitReminders(true);
                defaults.setFocusReminders(true);
                defaults.setProgramReminders(true);
                return defaults;
            });
        } catch (SQLException e) {
            throw new DataAccessException("Could not load notification preferences", e);
        }
    }

    public NotificationPreference updatePreferences(long userId, NotificationPreferenceRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        NotificationPreference preference = getPreferences(userId);
        if (request.habitReminders() != null) {
            preference.setHabitReminders(request.habitReminders());
        }
        if (request.focusReminders() != null) {
            preference.setFocusReminders(request.focusReminders());
        }
        if (request.programReminders() != null) {
            preference.setProgramReminders(request.programReminders());
        }
        try {
            return notificationDAO.upsertPreference(preference);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update notification preferences", e);
        }
    }

    public List<Notification> list(long userId) {
        try {
            return notificationDAO.findNotifications(userId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not list notifications", e);
        }
    }
}
