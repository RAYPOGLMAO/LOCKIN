package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.JournalDAO;
import com.lockin.model.JournalEntry;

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

public class JournalDAOImpl implements JournalDAO {

    private static final String COLUMNS = "id, user_id, habit_id, trigger, intensity, mood, notes, outcome, "
            + "created_at, updated_at";

    @Override
    public JournalEntry create(JournalEntry entry) throws SQLException {
        String sql = "INSERT INTO urge_log (user_id, habit_id, trigger, intensity, mood, notes, outcome) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING " + COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, entry.getUserId());
            if (entry.getHabitId() == null) {
                statement.setNull(2, java.sql.Types.BIGINT);
            } else {
                statement.setLong(2, entry.getHabitId());
            }
            statement.setString(3, entry.getTrigger());
            statement.setInt(4, entry.getIntensity());
            statement.setString(5, entry.getMood());
            statement.setString(6, entry.getNotes());
            statement.setString(7, entry.getOutcome());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        throw new SQLException("Unable to create journal entry");
    }

    @Override
    public Optional<JournalEntry> findByIdAndUserId(long id, long userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM urge_log WHERE id = ? AND user_id = ?";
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
    public List<JournalEntry> findByUserId(long userId, Long habitId, LocalDate from, LocalDate to,
                                           int limit, int offset) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM urge_log WHERE user_id = ?");
        appendFilters(sql, habitId, from, to);
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?");

        List<JournalEntry> entries = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            statement.setLong(index++, userId);
            index = bindFilters(statement, index, habitId, from, to);
            statement.setInt(index++, limit);
            statement.setInt(index, offset);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    entries.add(map(rs));
                }
            }
        }
        return entries;
    }

    @Override
    public long countByUserId(long userId, Long habitId, LocalDate from, LocalDate to) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM urge_log WHERE user_id = ?");
        appendFilters(sql, habitId, from, to);
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            statement.setLong(index++, userId);
            bindFilters(statement, index, habitId, from, to);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    @Override
    public boolean update(JournalEntry entry) throws SQLException {
        String sql = "UPDATE urge_log SET habit_id = ?, trigger = ?, intensity = ?, mood = ?, notes = ?, "
                + "outcome = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (entry.getHabitId() == null) {
                statement.setNull(1, java.sql.Types.BIGINT);
            } else {
                statement.setLong(1, entry.getHabitId());
            }
            statement.setString(2, entry.getTrigger());
            statement.setInt(3, entry.getIntensity());
            statement.setString(4, entry.getMood());
            statement.setString(5, entry.getNotes());
            statement.setString(6, entry.getOutcome());
            statement.setLong(7, entry.getId());
            statement.setLong(8, entry.getUserId());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean delete(long id, long userId) throws SQLException {
        String sql = "DELETE FROM urge_log WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            return statement.executeUpdate() == 1;
        }
    }

    private static void appendFilters(StringBuilder sql, Long habitId, LocalDate from, LocalDate to) {
        if (habitId != null) {
            sql.append(" AND habit_id = ?");
        }
        if (from != null) {
            sql.append(" AND created_at::date >= ?");
        }
        if (to != null) {
            sql.append(" AND created_at::date <= ?");
        }
    }

    private static int bindFilters(PreparedStatement statement, int index, Long habitId,
                                   LocalDate from, LocalDate to) throws SQLException {
        if (habitId != null) {
            statement.setLong(index++, habitId);
        }
        if (from != null) {
            statement.setDate(index++, Date.valueOf(from));
        }
        if (to != null) {
            statement.setDate(index++, Date.valueOf(to));
        }
        return index;
    }

    private static JournalEntry map(ResultSet rs) throws SQLException {
        JournalEntry entry = new JournalEntry();
        entry.setId(rs.getLong("id"));
        entry.setUserId(rs.getLong("user_id"));
        long habitId = rs.getLong("habit_id");
        entry.setHabitId(rs.wasNull() ? null : habitId);
        entry.setTrigger(rs.getString("trigger"));
        entry.setIntensity(rs.getInt("intensity"));
        entry.setMood(rs.getString("mood"));
        entry.setNotes(rs.getString("notes"));
        entry.setOutcome(rs.getString("outcome"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        entry.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        entry.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
        return entry;
    }
}
