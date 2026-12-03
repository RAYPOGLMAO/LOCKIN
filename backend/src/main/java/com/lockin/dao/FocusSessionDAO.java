package com.lockin.dao;

import com.lockin.model.FocusSession;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FocusSessionDAO {

    FocusSession create(FocusSession session) throws SQLException;

    boolean update(FocusSession session) throws SQLException;

    Optional<FocusSession> findByIdAndUserId(long id, long userId) throws SQLException;

    List<FocusSession> findByUserId(long userId, LocalDateTime from, LocalDateTime to) throws SQLException;
}
