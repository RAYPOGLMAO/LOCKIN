package com.lockin.dao;

import com.lockin.model.Goal;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface GoalDAO {

    List<Goal> findByUserId(long userId) throws SQLException;

    Optional<Goal> findByIdAndUserId(long id, long userId) throws SQLException;

    Goal create(Goal goal) throws SQLException;

    boolean update(Goal goal) throws SQLException;

    boolean delete(long id, long userId) throws SQLException;
}
