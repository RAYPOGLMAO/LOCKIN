package com.lockin.dao;

import com.lockin.model.BlockRule;
import com.lockin.model.BlockSchedule;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface BlockRuleDAO {

    List<BlockRule> findByUserId(long userId) throws SQLException;

    Optional<BlockRule> findByIdAndUserId(long id, long userId) throws SQLException;

    BlockRule create(BlockRule rule, List<BlockSchedule> schedules) throws SQLException;

    boolean update(BlockRule rule, List<BlockSchedule> schedules, boolean replaceSchedules) throws SQLException;

    boolean delete(long id, long userId) throws SQLException;
}
