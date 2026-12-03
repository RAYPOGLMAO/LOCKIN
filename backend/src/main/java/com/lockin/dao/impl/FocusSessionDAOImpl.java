package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.FocusSessionDAO;
import com.lockin.model.FocusSession;
import com.lockin.model.enums.FocusStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FocusSessionDAOImpl implements FocusSessionDAO {

    private static final String COLUMNS = "id, user_id, start_time, end_time, duration_seconds, status, created_at";

    @Override
    public FocusSession create(FocusSession session) throws SQLException {
        String sql = "INSERT INTO focus_session (user_id, start_time, end_time, duration_seconds, status) "
                + "VALUES (?, ?, ?, ?, ?) RETURNING " + COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, session.getUserId());
            statement.setTimestamp(2, Timestamp.valueOf(session.getStartTime()));
            if (session.getEndTime() == null) {
                statement.setNull(3, java.sql.Types.TIMESTAMP);
            } else {
                statement.setTimestamp(3, Timestamp.valueOf(session.getEndTime()));
            }
            if (session.getDurationSeconds() == null) {
                statement.setNull(4, java.sql.Types.INTEGER);
            } else {
                statement.setLong(4, session.getDurationSeconds());
            }
            statement.setString(5, session.getStatus().name());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        throw new SQLException("Unable to create focus session");
    }

    @Override
    public boolean update(FocusSession session) throws SQLException {
        String sql = "UPDATE focus_session SET start_time = ?, end_time = ?, duration_seconds = ?, status = ? "
                + "WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(session.getStartTime()));
            if (session.getEndTime() == null) {
                statement.setNull(2, java.sql.Types.TIMESTAMP);
            } else {
                statement.setTimestamp(2, Timestamp.valueOf(session.getEndTime()));
            }
            if (session.getDurationSeconds() == null) {
                statement.setNull(3, java.sql.Types.INTEGER);
            } else {
                statement.setLong(3, session.getDurationSeconds());
            }
            statement.setString(4, session.getStatus().name());
            statement.setLong(5, session.getId());
            statement.setLong(6, session.getUserId());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public Optional<FocusSession> findByIdAndUserId(long id, long userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM focus_session WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<FocusSession> findByUserId(long userId, LocalDateTime from, LocalDateTime to) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM focus_session WHERE user_id = ?");
        if (from != null) {
            sql.append(" AND start_time >= ?");
        }
        if (to != null) {
            sql.append(" AND start_time <= ?");
        }
        sql.append(" ORDER BY start_time DESC, id DESC");

        List<FocusSession> sessions = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            statement.setLong(index++, userId);
            if (from != null) {
                statement.setTimestamp(index++, Timestamp.valueOf(from));
            }
            if (to != null) {
                statement.setTimestamp(index, Timestamp.valueOf(to));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    sessions.add(map(rs));
                }
            }
        }
        return sessions;
    }

    private static FocusSession map(ResultSet rs) throws SQLException {
        FocusSession session = new FocusSession();
        session.setId(rs.getLong("id"));
        session.setUserId(rs.getLong("user_id"));
        Timestamp startTime = rs.getTimestamp("start_time");
        session.setStartTime(startTime == null ? null : startTime.toLocalDateTime());
        Timestamp endTime = rs.getTimestamp("end_time");
        session.setEndTime(endTime == null ? null : endTime.toLocalDateTime());
        long duration = rs.getLong("duration_seconds");
        session.setDurationSeconds(rs.wasNull() ? null : duration);
        session.setStatus(FocusStatus.valueOf(rs.getString("status")));
        Timestamp createdAt = rs.getTimestamp("created_at");
        session.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        return session;
    }
}
