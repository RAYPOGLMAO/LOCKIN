package com.lockin.dao;

import com.lockin.model.JournalEntry;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface JournalDAO {

    JournalEntry create(JournalEntry entry) throws SQLException;

    Optional<JournalEntry> findByIdAndUserId(long id, long userId) throws SQLException;

    List<JournalEntry> findByUserId(long userId, Long habitId, LocalDate from, LocalDate to,
                                    int limit, int offset) throws SQLException;

    long countByUserId(long userId, Long habitId, LocalDate from, LocalDate to) throws SQLException;

    boolean update(JournalEntry entry) throws SQLException;

    boolean delete(long id, long userId) throws SQLException;
}
