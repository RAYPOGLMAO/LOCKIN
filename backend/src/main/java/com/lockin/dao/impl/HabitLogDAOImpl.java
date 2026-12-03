package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.HabitLogDAO;
import com.lockin.model.HabitLog;
import com.lockin.model.enums.HabitLogStatus;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class HabitLogDAOImpl implements HabitLogDAO {

    private static final String COLUMNS = "id, habit_id, log_date, status, quantity, notes, created_at";

    @Override
    public HabitLog upsert(HabitLog log) throws SQLException {
        String sql = "INSERT INTO habit_log (habit_id, log_date, status, quantity, notes) VALUES (?, ?, ?, ?, ?) "
                + "ON CONFLICT (habit_id, log_date) DO UPDATE SET status = EXCLUDED.status, "
                + "quantity = EXCLUDED.quantity, notes = EXCLUDED.notes RETURNING " + COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, log.getHabitId());
            statement.setDate(2, Date.valueOf(log.getLogDate()));
            statement.setString(3, log.getStatus().name());
            statement.setBigDecimal(4, log.getQuantity());
            statement.setString(5, log.getNotes());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        throw new SQLException("Unable to save habit log");
    }

    @Override
    public Optional<HabitLog> findByHabitAndDate(long habitId, LocalDate logDate) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM habit_log WHERE habit_id = ? AND log_date = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, habitId);
            statement.setDate(2, Date.valueOf(logDate));
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<HabitLog> findByHabitId(long habitId, LocalDate from, LocalDate to) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM habit_log WHERE habit_id = ?");
        if (from != null) {
            sql.append(" AND log_date >= ?");
        }
        if (to != null) {
            sql.append(" AND log_date <= ?");
        }
        sql.append(" ORDER BY log_date DESC, id DESC");

        List<HabitLog> logs = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            statement.setLong(index++, habitId);
            if (from != null) {
                statement.setDate(index++, Date.valueOf(from));
            }
            if (to != null) {
                statement.setDate(index, Date.valueOf(to));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    logs.add(map(rs));
                }
            }
        }
        return logs;
    }

    @Override
    public List<HabitLog> findByUserIdAndRange(long userId, LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT l.id, l.habit_id, l.log_date, l.status, l.quantity, l.notes, l.created_at "
                + "FROM habit_log l JOIN habit h ON h.id = l.habit_id "
                + "WHERE h.user_id = ? AND l.log_date BETWEEN ? AND ? ORDER BY l.log_date DESC";
        List<HabitLog> logs = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setDate(2, Date.valueOf(from));
            statement.setDate(3, Date.valueOf(to));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    logs.add(map(rs));
                }
            }
        }
        return logs;
    }

    @Override
    public long countByUserIdAndDate(long userId, LocalDate logDate) throws SQLException {
        String sql = "SELECT COUNT(*) FROM habit_log l JOIN habit h ON h.id = l.habit_id "
                + "WHERE h.user_id = ? AND l.log_date = ? AND l.status IN ('COMPLETED', 'PARTIAL')";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setDate(2, Date.valueOf(logDate));
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private static HabitLog map(ResultSet rs) throws SQLException {
        HabitLog log = new HabitLog();
        log.setId(rs.getLong("id"));
        log.setHabitId(rs.getLong("habit_id"));
        Date logDate = rs.getDate("log_date");
        log.setLogDate(logDate == null ? null : logDate.toLocalDate());
        log.setStatus(HabitLogStatus.valueOf(rs.getString("status")));
        log.setQuantity(rs.getBigDecimal("quantity"));
        log.setNotes(rs.getString("notes"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        log.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        return log;
    }
}
