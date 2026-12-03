package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.BlockRuleDAO;
import com.lockin.model.BlockRule;
import com.lockin.model.BlockSchedule;
import com.lockin.model.enums.RestrictionType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BlockRuleDAOImpl implements BlockRuleDAO {

    private static final String RULE_COLUMNS = "id, user_id, application_identifier, restriction_type, "
            + "daily_limit_minutes, enabled, created_at, updated_at";
    private static final String SCHEDULE_COLUMNS = "id, block_rule_id, start_time, end_time, days_of_week, enabled";

    @Override
    public List<BlockRule> findByUserId(long userId) throws SQLException {
        String sql = "SELECT " + RULE_COLUMNS + " FROM block_rule WHERE user_id = ? ORDER BY created_at DESC, id DESC";
        List<BlockRule> rules = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    BlockRule rule = mapRule(rs);
                    rule.setSchedules(loadSchedules(connection, rule.getId()));
                    rules.add(rule);
                }
            }
        }
        return rules;
    }

    @Override
    public Optional<BlockRule> findByIdAndUserId(long id, long userId) throws SQLException {
        String sql = "SELECT " + RULE_COLUMNS + " FROM block_rule WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    BlockRule rule = mapRule(rs);
                    rule.setSchedules(loadSchedules(connection, rule.getId()));
                    return Optional.of(rule);
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public BlockRule create(BlockRule rule, List<BlockSchedule> schedules) throws SQLException {
        String sql = "INSERT INTO block_rule (user_id, application_identifier, restriction_type, "
                + "daily_limit_minutes, enabled) VALUES (?, ?, ?, ?, ?) RETURNING " + RULE_COLUMNS;
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                BlockRule created;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setLong(1, rule.getUserId());
                    statement.setString(2, rule.getApplicationIdentifier());
                    statement.setString(3, rule.getRestrictionType().name());
                    if (rule.getDailyLimitMinutes() == null) {
                        statement.setNull(4, java.sql.Types.INTEGER);
                    } else {
                        statement.setInt(4, rule.getDailyLimitMinutes());
                    }
                    statement.setBoolean(5, rule.isEnabled());
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Unable to create block rule");
                        }
                        created = mapRule(rs);
                    }
                }

                List<BlockSchedule> createdSchedules = insertSchedules(connection, created.getId(), schedules);
                created.setSchedules(createdSchedules);
                connection.commit();
                return created;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public boolean update(BlockRule rule, List<BlockSchedule> schedules, boolean replaceSchedules) throws SQLException {
        String sql = "UPDATE block_rule SET application_identifier = ?, restriction_type = ?, "
                + "daily_limit_minutes = ?, enabled = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, rule.getApplicationIdentifier());
                    statement.setString(2, rule.getRestrictionType().name());
                    if (rule.getDailyLimitMinutes() == null) {
                        statement.setNull(3, java.sql.Types.INTEGER);
                    } else {
                        statement.setInt(3, rule.getDailyLimitMinutes());
                    }
                    statement.setBoolean(4, rule.isEnabled());
                    statement.setLong(5, rule.getId());
                    statement.setLong(6, rule.getUserId());
                    if (statement.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }

                if (replaceSchedules) {
                    try (PreparedStatement delete = connection.prepareStatement(
                            "DELETE FROM block_schedule WHERE block_rule_id = ?")) {
                        delete.setLong(1, rule.getId());
                        delete.executeUpdate();
                    }
                    insertSchedules(connection, rule.getId(), schedules);
                }

                connection.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public boolean delete(long id, long userId) throws SQLException {
        String sql = "DELETE FROM block_rule WHERE id = ? AND user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            return statement.executeUpdate() == 1;
        }
    }

    private static List<BlockSchedule> insertSchedules(Connection connection, long ruleId,
                                                        List<BlockSchedule> schedules) throws SQLException {
        List<BlockSchedule> created = new ArrayList<>();
        if (schedules == null || schedules.isEmpty()) {
            return created;
        }
        String sql = "INSERT INTO block_schedule (block_rule_id, start_time, end_time, days_of_week, enabled) "
                + "VALUES (?, ?, ?, ?, ?) RETURNING " + SCHEDULE_COLUMNS;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (BlockSchedule schedule : schedules) {
                statement.setLong(1, ruleId);
                statement.setTime(2, Time.valueOf(schedule.getStartTime()));
                statement.setTime(3, Time.valueOf(schedule.getEndTime()));
                statement.setString(4, schedule.getDaysOfWeek());
                statement.setBoolean(5, schedule.isEnabled());
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        created.add(mapSchedule(rs));
                    }
                }
            }
        }
        return created;
    }

    private static List<BlockSchedule> loadSchedules(Connection connection, long ruleId) throws SQLException {
        String sql = "SELECT " + SCHEDULE_COLUMNS + " FROM block_schedule WHERE block_rule_id = ? ORDER BY id";
        List<BlockSchedule> schedules = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ruleId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    schedules.add(mapSchedule(rs));
                }
            }
        }
        return schedules;
    }

    private static BlockRule mapRule(ResultSet rs) throws SQLException {
        BlockRule rule = new BlockRule();
        rule.setId(rs.getLong("id"));
        rule.setUserId(rs.getLong("user_id"));
        rule.setApplicationIdentifier(rs.getString("application_identifier"));
        rule.setRestrictionType(RestrictionType.valueOf(rs.getString("restriction_type")));
        int dailyLimit = rs.getInt("daily_limit_minutes");
        rule.setDailyLimitMinutes(rs.wasNull() ? null : dailyLimit);
        rule.setEnabled(rs.getBoolean("enabled"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        rule.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        rule.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
        return rule;
    }

    private static BlockSchedule mapSchedule(ResultSet rs) throws SQLException {
        BlockSchedule schedule = new BlockSchedule();
        schedule.setId(rs.getLong("id"));
        schedule.setBlockRuleId(rs.getLong("block_rule_id"));
        Time start = rs.getTime("start_time");
        schedule.setStartTime(start == null ? null : start.toLocalTime());
        Time end = rs.getTime("end_time");
        schedule.setEndTime(end == null ? null : end.toLocalTime());
        schedule.setDaysOfWeek(rs.getString("days_of_week"));
        schedule.setEnabled(rs.getBoolean("enabled"));
        return schedule;
    }
}
