package com.lockin.dao;

import com.lockin.model.Notification;
import com.lockin.model.NotificationPreference;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface NotificationDAO {

    Optional<NotificationPreference> findPreferenceByUserId(long userId) throws SQLException;

    NotificationPreference upsertPreference(NotificationPreference preference) throws SQLException;

    List<Notification> findNotifications(long userId) throws SQLException;
}
