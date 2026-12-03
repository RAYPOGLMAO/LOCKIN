package com.lockin.dao;

import com.lockin.model.Enrollment;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EnrollmentDAO {

    Enrollment create(long userId, long programId, LocalDate startDate) throws SQLException;

    Optional<Enrollment> findByIdAndUserId(long id, long userId) throws SQLException;

    Optional<Enrollment> findByUserAndProgram(long userId, long programId) throws SQLException;

    List<Enrollment> findByUserId(long userId) throws SQLException;

    int countTasks(long programId) throws SQLException;

    int countCompletedTasks(long enrollmentId) throws SQLException;

    boolean completeTask(long enrollmentId, long userId, long taskId) throws SQLException;

    List<Long> findCompletedTaskIds(long enrollmentId) throws SQLException;
}
