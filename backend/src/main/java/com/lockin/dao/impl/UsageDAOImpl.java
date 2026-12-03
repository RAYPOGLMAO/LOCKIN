package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.UsageDAO;
import com.lockin.model.AppUsageSummary;
import com.lockin.model.UsageBucket;
import com.lockin.model.UsageRecord;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class UsageDAOImpl implements UsageDAO {

    private static final String COLUMNS = "id, user_id, application_identifier, usage_date, "
            + "usage_duration_seconds, created_at";

    @Override
    public void createAll(List<UsageRecord> records) throws SQLException {
        if (records == null || records.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO usage_record (user_id, application_identifier, usage_date, "
                + "usage_duration_seconds) VALUES (?, ?, ?, ?)";
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (UsageRecord record : records) {
                    statement.setLong(1, record.getUserId());
                    statement.setString(2, record.getApplicationIdentifier());
                    statement.setDate(3, Date.valueOf(record.getUsageDate()));
                    statement.setInt(4, record.getUsageDurationSeconds());
                    statement.addBatch();
                }
                statement.executeBatch();
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public List<UsageRecord> findByUserId(long userId, LocalDate from, LocalDate to,
                                          String applicationIdentifier, int limit, int offset) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM usage_record WHERE user_id = ?");
        appendFilters(sql, from, to, applicationIdentifier);
        sql.append(" ORDER BY usage_date DESC, id DESC LIMIT ? OFFSET ?");

        List<UsageRecord> records = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            statement.setLong(index++, userId);
            index = bindFilters(statement, index, from, to, applicationIdentifier);
            statement.setInt(index++, limit);
            statement.setInt(index, offset);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    records.add(map(rs));
                }
            }
        }
        return records;
    }

    @Override
    public long countByUserId(long userId, LocalDate from, LocalDate to,
                              String applicationIdentifier) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM usage_record WHERE user_id = ?");
        appendFilters(sql, from, to, applicationIdentifier);
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            statement.setLong(index++, userId);
            bindFilters(statement, index, from, to, applicationIdentifier);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    @Override
    public long totalSeconds(long userId, LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT COALESCE(SUM(usage_duration_seconds), 0) FROM usage_record "
                + "WHERE user_id = ? AND usage_date BETWEEN ? AND ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setDate(2, Date.valueOf(from));
            statement.setDate(3, Date.valueOf(to));
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    @Override
    public List<AppUsageSummary> totalByApplication(long userId, LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT application_identifier, SUM(usage_duration_seconds) AS total_seconds "
                + "FROM usage_record WHERE user_id = ? AND usage_date BETWEEN ? AND ? "
                + "GROUP BY application_identifier ORDER BY total_seconds DESC";
        List<AppUsageSummary> summaries = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setDate(2, Date.valueOf(from));
            statement.setDate(3, Date.valueOf(to));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    summaries.add(new AppUsageSummary(rs.getString("application_identifier"),
                            rs.getLong("total_seconds")));
                }
            }
        }
        return summaries;
    }

    @Override
    public List<UsageBucket> totalByPeriod(long userId, LocalDate from, LocalDate to, String period) throws SQLException {
        String unit = switch (period == null ? "DAY" : period.toUpperCase()) {
            case "WEEK" -> "week";
            case "MONTH" -> "month";
            default -> "day";
        };
        String sql = "SELECT date_trunc('" + unit + "', usage_date)::date AS period_start, "
                + "SUM(usage_duration_seconds) AS total_seconds FROM usage_record "
                + "WHERE user_id = ? AND usage_date BETWEEN ? AND ? "
                + "GROUP BY period_start ORDER BY period_start";
        List<UsageBucket> buckets = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setDate(2, Date.valueOf(from));
            statement.setDate(3, Date.valueOf(to));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Date periodStart = rs.getDate("period_start");
                    buckets.add(new UsageBucket(periodStart == null ? null : periodStart.toLocalDate(),
                            rs.getLong("total_seconds")));
                }
            }
        }
        return buckets;
    }

    private static void appendFilters(StringBuilder sql, LocalDate from, LocalDate to, String applicationIdentifier) {
        if (from != null) {
            sql.append(" AND usage_date >= ?");
        }
        if (to != null) {
            sql.append(" AND usage_date <= ?");
        }
        if (applicationIdentifier != null) {
            sql.append(" AND application_identifier = ?");
        }
    }

    private static int bindFilters(PreparedStatement statement, int index, LocalDate from, LocalDate to,
                                   String applicationIdentifier) throws SQLException {
        if (from != null) {
            statement.setDate(index++, Date.valueOf(from));
        }
        if (to != null) {
            statement.setDate(index++, Date.valueOf(to));
        }
        if (applicationIdentifier != null) {
            statement.setString(index++, applicationIdentifier);
        }
        return index;
    }

    private static UsageRecord map(ResultSet rs) throws SQLException {
        UsageRecord record = new UsageRecord();
        record.setId(rs.getLong("id"));
        record.setUserId(rs.getLong("user_id"));
        record.setApplicationIdentifier(rs.getString("application_identifier"));
        Date usageDate = rs.getDate("usage_date");
        record.setUsageDate(usageDate == null ? null : usageDate.toLocalDate());
        record.setUsageDurationSeconds(rs.getInt("usage_duration_seconds"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        record.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        return record;
    }
}
