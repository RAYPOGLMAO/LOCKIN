package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.ProgramDAO;
import com.lockin.model.Program;
import com.lockin.model.ProgramTask;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProgramDAOImpl implements ProgramDAO {

    private static final String PROGRAM_COLUMNS = "id, title, description, duration_days, creator_id, created_at, updated_at";
    private static final String TASK_COLUMNS = "id, program_id, title, description, day_number, created_at";

    @Override
    public List<Program> findAll() throws SQLException {
        String sql = "SELECT " + PROGRAM_COLUMNS + " FROM program ORDER BY created_at DESC, id DESC";
        List<Program> programs = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                programs.add(mapProgram(rs));
            }
        }
        return programs;
    }

    @Override
    public Optional<Program> findById(long id) throws SQLException {
        String sql = "SELECT " + PROGRAM_COLUMNS + " FROM program WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapProgram(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Program createWithTasks(Program program, List<ProgramTask> tasks) throws SQLException {
        String sql = "INSERT INTO program (title, description, duration_days, creator_id) "
                + "VALUES (?, ?, ?, ?) RETURNING " + PROGRAM_COLUMNS;
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Program created;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, program.getTitle());
                    statement.setString(2, program.getDescription());
                    statement.setInt(3, program.getDurationDays());
                    statement.setLong(4, program.getCreatorId());
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Unable to create program");
                        }
                        created = mapProgram(rs);
                    }
                }

                String taskSql = "INSERT INTO program_task (program_id, title, description, day_number) "
                        + "VALUES (?, ?, ?, ?) RETURNING " + TASK_COLUMNS;
                List<ProgramTask> createdTasks = new ArrayList<>();
                try (PreparedStatement statement = connection.prepareStatement(taskSql)) {
                    for (ProgramTask task : tasks) {
                        statement.setLong(1, created.getId());
                        statement.setString(2, task.getTitle());
                        statement.setString(3, task.getDescription());
                        statement.setInt(4, task.getDayNumber());
                        try (ResultSet rs = statement.executeQuery()) {
                            if (rs.next()) {
                                createdTasks.add(mapTask(rs));
                            }
                        }
                    }
                }
                created.setTasks(createdTasks);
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
    public boolean update(Program program) throws SQLException {
        String sql = "UPDATE program SET title = ?, description = ?, duration_days = ?, "
                + "updated_at = CURRENT_TIMESTAMP WHERE id = ? AND creator_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, program.getTitle());
            statement.setString(2, program.getDescription());
            statement.setInt(3, program.getDurationDays());
            statement.setLong(4, program.getId());
            statement.setLong(5, program.getCreatorId());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean delete(long id, long creatorId) throws SQLException {
        String sql = "DELETE FROM program WHERE id = ? AND creator_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, creatorId);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public List<ProgramTask> findTasks(long programId) throws SQLException {
        String sql = "SELECT " + TASK_COLUMNS + " FROM program_task WHERE program_id = ? ORDER BY day_number, id";
        List<ProgramTask> tasks = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, programId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    tasks.add(mapTask(rs));
                }
            }
        }
        return tasks;
    }

    @Override
    public Optional<ProgramTask> findTask(long programId, long taskId) throws SQLException {
        String sql = "SELECT " + TASK_COLUMNS + " FROM program_task WHERE id = ? AND program_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, taskId);
            statement.setLong(2, programId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapTask(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public ProgramTask addTask(long programId, ProgramTask task) throws SQLException {
        String sql = "INSERT INTO program_task (program_id, title, description, day_number) "
                + "VALUES (?, ?, ?, ?) RETURNING " + TASK_COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, programId);
            statement.setString(2, task.getTitle());
            statement.setString(3, task.getDescription());
            statement.setInt(4, task.getDayNumber());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapTask(rs);
                }
            }
        }
        throw new SQLException("Unable to create program task");
    }

    @Override
    public boolean updateTask(long programId, long taskId, ProgramTask task) throws SQLException {
        String sql = "UPDATE program_task SET title = ?, description = ?, day_number = ? "
                + "WHERE id = ? AND program_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, task.getTitle());
            statement.setString(2, task.getDescription());
            statement.setInt(3, task.getDayNumber());
            statement.setLong(4, taskId);
            statement.setLong(5, programId);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean deleteTask(long programId, long taskId) throws SQLException {
        String sql = "DELETE FROM program_task WHERE id = ? AND program_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, taskId);
            statement.setLong(2, programId);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public int maxTaskDay(long programId) throws SQLException {
        String sql = "SELECT COALESCE(MAX(day_number), 0) FROM program_task WHERE program_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, programId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static Program mapProgram(ResultSet rs) throws SQLException {
        Program program = new Program();
        program.setId(rs.getLong("id"));
        program.setTitle(rs.getString("title"));
        program.setDescription(rs.getString("description"));
        program.setDurationDays(rs.getInt("duration_days"));
        program.setCreatorId(rs.getLong("creator_id"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        program.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        program.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
        return program;
    }

    private static ProgramTask mapTask(ResultSet rs) throws SQLException {
        ProgramTask task = new ProgramTask();
        task.setId(rs.getLong("id"));
        task.setProgramId(rs.getLong("program_id"));
        task.setTitle(rs.getString("title"));
        task.setDescription(rs.getString("description"));
        task.setDayNumber(rs.getInt("day_number"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        task.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        return task;
    }
}
