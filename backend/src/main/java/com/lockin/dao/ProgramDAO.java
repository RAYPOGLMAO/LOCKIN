package com.lockin.dao;

import com.lockin.model.Program;
import com.lockin.model.ProgramTask;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ProgramDAO {

    List<Program> findAll() throws SQLException;

    Optional<Program> findById(long id) throws SQLException;

    Program createWithTasks(Program program, List<ProgramTask> tasks) throws SQLException;

    boolean update(Program program) throws SQLException;

    boolean delete(long id, long creatorId) throws SQLException;

    List<ProgramTask> findTasks(long programId) throws SQLException;

    Optional<ProgramTask> findTask(long programId, long taskId) throws SQLException;

    ProgramTask addTask(long programId, ProgramTask task) throws SQLException;

    boolean updateTask(long programId, long taskId, ProgramTask task) throws SQLException;

    boolean deleteTask(long programId, long taskId) throws SQLException;

    int maxTaskDay(long programId) throws SQLException;
}
