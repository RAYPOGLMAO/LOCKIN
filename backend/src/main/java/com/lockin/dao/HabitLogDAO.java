package com.lockin.dao;

import com.lockin.model.HabitLog;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HabitLogDAO {

    HabitLog upsert(HabitLog log) throws SQLException;

    Optional<HabitLog> findByHabitAndDate(long habitId, LocalDate logDate) throws SQLException;

    List<HabitLog> findByHabitId(long habitId, LocalDate from, LocalDate to) throws SQLException;

    List<HabitLog> findByUserIdAndRange(long userId, LocalDate from, LocalDate to) throws SQLException;

    long countByUserIdAndDate(long userId, LocalDate logDate) throws SQLException;
}
