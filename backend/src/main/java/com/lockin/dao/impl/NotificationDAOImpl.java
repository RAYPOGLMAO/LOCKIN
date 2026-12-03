package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.NotificationDAO;
import com.lockin.model.Notification;
import com.lockin.model.NotificationPreference;
import com.lockin.model.enums.NotificationStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NotificationDAOImpl implements NotificationDAO {

    private static final String PREFERENCE_COLUMNS = "user_id, habit_reminders, focus_reminders, "
            + "program_reminders, updated_at";
    private static final String NOTIFICATION_COLUMNS = "id, user_id, type, message, scheduled_at, status, created_at";

    @Override
    public Optional<NotificationPreference> findPreferenceByUserId(long userId) throws SQLException {
        String sql = "SELECT " + PREFERENCE_COLUMNS + " FROM notification_preference WHERE user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapPreference(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public NotificationPreference upsertPreference(NotificationPreference preference) throws SQLException {
        String sql = "INSERT INTO notification_preference (user_id, habit_reminders, focus_reminders, "
                + "program_reminders, updated_at) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) "
                + "ON CONFLICT (user_id) DO UPDATE SET habit_reminders = EXCLUDED.habit_reminders, "
                + "focus_reminders = EXCLUDED.focus_reminders, program_reminders = EXCLUDED.program_reminders, "
                + "updated_at = CURRENT_TIMESTAMP RETURNING " + PREFERENCE_COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, preference.getUserId());
            statement.setBoolean(2, preference.isHabitReminders());
            statement.setBoolean(3, preference.isFocusReminders());
            statement.setBoolean(4, preference.isProgramReminders());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapPreference(rs);
                }
            }
        }
        throw new SQLException("Unable to save notification preferences");
    }

    @Override
    public List<Notification> findNotifications(long userId) throws SQLException {
        String sql = "SELECT " + NOTIFICATION_COLUMNS + " FROM notification WHERE user_id = ? "
                + "ORDER BY created_at DESC, id DESC";
        List<Notification> notifications = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    notifications.add(mapNotification(rs));
                }
            }
        }
        return notifications;
    }

    private static NotificationPreference mapPreference(ResultSet rs) throws SQLException {
        NotificationPreference preference = new NotificationPreference();
        preference.setUserId(rs.getLong("user_id"));
        preference.setHabitReminders(rs.getBoolean("habit_reminders"));
        preference.setFocusReminders(rs.getBoolean("focus_reminders"));
        preference.setProgramReminders(rs.getBoolean("program_reminders"));
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        preference.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
        return preference;
    }

    private static Notification mapNotification(ResultSet rs) throws SQLException {
        Notification notification = new Notification();
        notification.setId(rs.getLong("id"));
        notification.setUserId(rs.getLong("user_id"));
        notification.setType(rs.getString("type"));
        notification.setMessage(rs.getString("message"));
        Timestamp scheduledAt = rs.getTimestamp("scheduled_at");
        notification.setScheduledAt(scheduledAt == null ? null : scheduledAt.toLocalDateTime());
        notification.setStatus(NotificationStatus.valueOf(rs.getString("status")));
        Timestamp createdAt = rs.getTimestamp("created_at");
        notification.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        return notification;
    }
}
