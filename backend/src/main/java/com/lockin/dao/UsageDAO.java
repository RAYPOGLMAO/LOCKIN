package com.lockin.dao;

import com.lockin.model.AppUsageSummary;
import com.lockin.model.UsageBucket;
import com.lockin.model.UsageRecord;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public interface UsageDAO {

    void createAll(List<UsageRecord> records) throws SQLException;

    List<UsageRecord> findByUserId(long userId, LocalDate from, LocalDate to,
                                   String applicationIdentifier, int limit, int offset) throws SQLException;

    long countByUserId(long userId, LocalDate from, LocalDate to, String applicationIdentifier) throws SQLException;

    long totalSeconds(long userId, LocalDate from, LocalDate to) throws SQLException;

    List<AppUsageSummary> totalByApplication(long userId, LocalDate from, LocalDate to) throws SQLException;

    List<UsageBucket> totalByPeriod(long userId, LocalDate from, LocalDate to, String period) throws SQLException;
}
