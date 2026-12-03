package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.GoalDAO;
import com.lockin.model.Goal;
import com.lockin.model.enums.GoalStatus;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GoalDAOImpl implements GoalDAO {

    private static final String COLUMNS = "id, user_id, habit_id, title, description, deadline, status, "
            + "progress_percent, created_at, updated_at";

    @Override
    public List<Goal> findByUserId(long userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM goal WHERE user_id = ? "
                + "ORDER BY deadline NULLS LAST, created_at DESC";
        List<Goal> goals = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    goals.add(map(rs));
                }
            }
        }
        return goals;
    }

    @Override
    public Optional<Goal> findByIdAndUserId(long id, long userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM goal WHERE id = ? AND user_id = ?";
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
    public Goal create(Goal goal) throws SQLException {
        String sql = "INSERT INTO goal (user_id, habit_id, title, description, deadline, status, progress_percent) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING " + COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, goal.getUserId());
            if (goal.getHabitId() == null) {
                statement.setNull(2, java.sql.Types.BIGINT);
            } else {
                statement.setLong(2, goal.getHabitId());
            }
            statement.setString(3, goal.getTitle());
            statement.setString(4, goal.getDescription());
            if (goal.getDeadline() == null) {
                statement.setNull(5, java.sql.Types.DATE);
            } else {
                statement.setDate(5, Date.valueOf(goal.getDeadline()));
            }
            statement.setString(6, goal.getStatus().name());
            statement.setInt(7, goal.getProgressPercent());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        throw new SQLException("Unable to create goal");
    }

    @Override
    public boolean update(Goal goal) throws SQLException {
        String sql = "UPDATE goal SET habit_id = ?, title = ?, description = ?, deadline = ?, status = ?, "
                + "progress_percent = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (goal.getHabitId() == null) {
                statement.setNull(1, java.sql.Types.BIGINT);
            } else {
                statement.setLong(1, goal.getHabitId());
            }
            statement.setString(2, goal.getTitle());
            statement.setString(3, goal.getDescription());
            if (goal.getDeadline() == null) {
                statement.setNull(4, java.sql.Types.DATE);
            } else {
                statement.setDate(4, Date.valueOf(goal.getDeadline()));
            }
            statement.setString(5, goal.getStatus().name());
            statement.setInt(6, goal.getProgressPercent());
            statement.setLong(7, goal.getId());
            statement.setLong(8, goal.getUserId());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean delete(long id, long userId) throws SQLException {
        String sql = "DELETE FROM goal WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            return statement.executeUpdate() == 1;
        }
    }

    private static Goal map(ResultSet rs) throws SQLException {
        Goal goal = new Goal();
        goal.setId(rs.getLong("id"));
        goal.setUserId(rs.getLong("user_id"));
        long habitId = rs.getLong("habit_id");
        goal.setHabitId(rs.wasNull() ? null : habitId);
        goal.setTitle(rs.getString("title"));
        goal.setDescription(rs.getString("description"));
        Date deadline = rs.getDate("deadline");
        goal.setDeadline(deadline == null ? null : deadline.toLocalDate());
        goal.setStatus(GoalStatus.valueOf(rs.getString("status")));
        goal.setProgressPercent(rs.getInt("progress_percent"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        goal.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        goal.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
        return goal;
    }
}
