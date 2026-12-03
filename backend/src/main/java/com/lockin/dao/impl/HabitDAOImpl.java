package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.HabitDAO;
import com.lockin.model.Habit;
import com.lockin.model.enums.HabitStatus;
import com.lockin.model.enums.HabitType;
import com.lockin.model.enums.TargetFrequency;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class HabitDAOImpl implements HabitDAO {

    private static final String COLUMNS = "id, user_id, name, description, category, habit_type, target_value, "
            + "target_unit, target_frequency, start_date, status, completed, created_at, updated_at";

    @Override
    public List<Habit> findByUserId(long userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM habit WHERE user_id = ? ORDER BY created_at DESC, id DESC";
        List<Habit> habits = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    habits.add(map(rs));
                }
            }
        }
        return habits;
    }

    @Override
    public Optional<Habit> findByIdAndUserId(long id, long userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM habit WHERE id = ? AND user_id = ?";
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
    public Habit create(Habit habit) throws SQLException {
        String sql = "INSERT INTO habit (user_id, name, description, category, habit_type, target_value, "
                + "target_unit, target_frequency, start_date, status, completed) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING " + COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, habit.getUserId());
            statement.setString(2, habit.getName());
            statement.setString(3, habit.getDescription());
            statement.setString(4, habit.getCategory());
            statement.setString(5, habit.getHabitType().name());
            statement.setBigDecimal(6, habit.getTargetValue());
            statement.setString(7, habit.getTargetUnit());
            statement.setString(8, habit.getTargetFrequency().name());
            statement.setDate(9, Date.valueOf(habit.getStartDate()));
            statement.setString(10, habit.getStatus().name());
            statement.setBoolean(11, habit.isCompleted());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        throw new SQLException("Unable to create habit");
    }

    @Override
    public boolean update(Habit habit) throws SQLException {
        String sql = "UPDATE habit SET name = ?, description = ?, category = ?, habit_type = ?, target_value = ?, "
                + "target_unit = ?, target_frequency = ?, start_date = ?, status = ?, completed = ?, "
                + "updated_at = CURRENT_TIMESTAMP WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, habit.getName());
            statement.setString(2, habit.getDescription());
            statement.setString(3, habit.getCategory());
            statement.setString(4, habit.getHabitType().name());
            statement.setBigDecimal(5, habit.getTargetValue());
            statement.setString(6, habit.getTargetUnit());
            statement.setString(7, habit.getTargetFrequency().name());
            statement.setDate(8, Date.valueOf(habit.getStartDate()));
            statement.setString(9, habit.getStatus().name());
            statement.setBoolean(10, habit.isCompleted());
            statement.setLong(11, habit.getId());
            statement.setLong(12, habit.getUserId());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean delete(long id, long userId) throws SQLException {
        String sql = "DELETE FROM habit WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            return statement.executeUpdate() == 1;
        }
    }

    private static Habit map(ResultSet rs) throws SQLException {
        Habit habit = new Habit();
        habit.setId(rs.getLong("id"));
        habit.setUserId(rs.getLong("user_id"));
        habit.setName(rs.getString("name"));
        habit.setDescription(rs.getString("description"));
        habit.setCategory(rs.getString("category"));
        habit.setHabitType(HabitType.valueOf(rs.getString("habit_type")));
        habit.setTargetValue(rs.getBigDecimal("target_value"));
        habit.setTargetUnit(rs.getString("target_unit"));
        habit.setTargetFrequency(TargetFrequency.valueOf(rs.getString("target_frequency")));
        Date startDate = rs.getDate("start_date");
        habit.setStartDate(startDate == null ? null : startDate.toLocalDate());
        habit.setStatus(HabitStatus.valueOf(rs.getString("status")));
        habit.setCompleted(rs.getBoolean("completed"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        habit.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        habit.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
        return habit;
    }
}
