package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.EnrollmentDAO;
import com.lockin.model.Enrollment;
import com.lockin.model.enums.EnrollmentStatus;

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

public class EnrollmentDAOImpl implements EnrollmentDAO {

    private static final String COLUMNS = "id, user_id, program_id, start_date, end_date, status, created_at, updated_at";

    @Override
    public Enrollment create(long userId, long programId, LocalDate startDate) throws SQLException {
        String sql = "INSERT INTO program_enrollment (user_id, program_id, start_date) VALUES (?, ?, ?) "
                + "RETURNING " + COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, programId);
            statement.setDate(3, Date.valueOf(startDate));
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        throw new SQLException("Unable to create enrollment");
    }

    @Override
    public Optional<Enrollment> findByIdAndUserId(long id, long userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM program_enrollment WHERE id = ? AND user_id = ?";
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
    public Optional<Enrollment> findByUserAndProgram(long userId, long programId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM program_enrollment WHERE user_id = ? AND program_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, programId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Enrollment> findByUserId(long userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM program_enrollment WHERE user_id = ? "
                + "ORDER BY created_at DESC, id DESC";
        List<Enrollment> enrollments = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    enrollments.add(map(rs));
                }
            }
        }
        return enrollments;
    }

    @Override
    public int countTasks(long programId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM program_task WHERE program_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, programId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public int countCompletedTasks(long enrollmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM enrollment_task_completion WHERE enrollment_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, enrollmentId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public boolean completeTask(long enrollmentId, long userId, long taskId) throws SQLException {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long programId;
                String enrollmentSql = "SELECT program_id FROM program_enrollment "
                        + "WHERE id = ? AND user_id = ? FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(enrollmentSql)) {
                    statement.setLong(1, enrollmentId);
                    statement.setLong(2, userId);
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) {
                            connection.rollback();
                            return false;
                        }
                        programId = rs.getLong("program_id");
                    }
                }

                String taskSql = "SELECT 1 FROM program_task WHERE id = ? AND program_id = ?";
                try (PreparedStatement statement = connection.prepareStatement(taskSql)) {
                    statement.setLong(1, taskId);
                    statement.setLong(2, programId);
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) {
                            connection.rollback();
                            return false;
                        }
                    }
                }

                String insertSql = "INSERT INTO enrollment_task_completion (enrollment_id, task_id) "
                        + "VALUES (?, ?) ON CONFLICT (enrollment_id, task_id) DO NOTHING";
                try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                    statement.setLong(1, enrollmentId);
                    statement.setLong(2, taskId);
                    statement.executeUpdate();
                }

                int totalTasks = countTasks(connection, programId);
                int completedTasks = countCompletedTasks(connection, enrollmentId);
                if (totalTasks > 0 && completedTasks >= totalTasks) {
                    String updateSql = "UPDATE program_enrollment SET status = 'COMPLETED', "
                            + "end_date = CURRENT_DATE, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
                    try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                        statement.setLong(1, enrollmentId);
                        statement.executeUpdate();
                    }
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
    public List<Long> findCompletedTaskIds(long enrollmentId) throws SQLException {
        String sql = "SELECT task_id FROM enrollment_task_completion WHERE enrollment_id = ? ORDER BY completed_at";
        List<Long> taskIds = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, enrollmentId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    taskIds.add(rs.getLong(1));
                }
            }
        }
        return taskIds;
    }

    private static int countTasks(Connection connection, long programId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM program_task WHERE program_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, programId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static int countCompletedTasks(Connection connection, long enrollmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM enrollment_task_completion WHERE enrollment_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, enrollmentId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static Enrollment map(ResultSet rs) throws SQLException {
        Enrollment enrollment = new Enrollment();
        enrollment.setId(rs.getLong("id"));
        enrollment.setUserId(rs.getLong("user_id"));
        enrollment.setProgramId(rs.getLong("program_id"));
        Date startDate = rs.getDate("start_date");
        enrollment.setStartDate(startDate == null ? null : startDate.toLocalDate());
        Date endDate = rs.getDate("end_date");
        enrollment.setEndDate(endDate == null ? null : endDate.toLocalDate());
        enrollment.setStatus(EnrollmentStatus.valueOf(rs.getString("status")));
        Timestamp createdAt = rs.getTimestamp("created_at");
        enrollment.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        enrollment.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
        return enrollment;
    }
}
