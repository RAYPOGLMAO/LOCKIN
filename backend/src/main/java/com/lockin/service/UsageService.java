package com.lockin.service;

import com.lockin.dao.UsageDAO;
import com.lockin.dao.impl.UsageDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.ValidationException;
import com.lockin.model.PageResult;
import com.lockin.model.UsageRecord;
import com.lockin.model.UsageRequest;
import com.lockin.model.UsageStatistics;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class UsageService {

    private static final int MAX_DAILY_SECONDS = 86_400;

    private final UsageDAO usageDAO;

    public UsageService() {
        this(new UsageDAOImpl());
    }

    public UsageService(UsageDAO usageDAO) {
        this.usageDAO = usageDAO;
    }

    public void record(long userId, List<UsageRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new ValidationException("At least one usage record is required");
        }
        List<UsageRecord> records = new ArrayList<>();
        for (UsageRequest request : requests) {
            if (request == null) {
                throw new ValidationException("Usage record is required");
            }
            UsageRecord record = new UsageRecord();
            record.setUserId(userId);
            record.setApplicationIdentifier(ValidationUtil.required(request.applicationIdentifier(),
                    "Application identifier", 255));
            record.setUsageDate(request.usageDate() == null ? LocalDate.now() : request.usageDate());
            record.setUsageDurationSeconds(ValidationUtil.requiredIntInRange(request.usageDurationSeconds(),
                    "Usage duration in seconds", 0, MAX_DAILY_SECONDS));
            records.add(record);
        }
        try {
            usageDAO.createAll(records);
        } catch (SQLException e) {
            throw new DataAccessException("Could not store usage records", e);
        }
    }

    public PageResult<UsageRecord> list(long userId, LocalDate from, LocalDate to,
                                        String applicationIdentifier, int page, int size) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("Start date must be before end date");
        }
        String application = ValidationUtil.trimToNull(applicationIdentifier);
        int offset = (page - 1) * size;
        try {
            List<UsageRecord> records = usageDAO.findByUserId(userId, from, to, application, size, offset);
            long total = usageDAO.countByUserId(userId, from, to, application);
            return new PageResult<>(records, page, size, total);
        } catch (SQLException e) {
            throw new DataAccessException("Could not list usage records", e);
        }
    }

    public UsageStatistics statistics(long userId, LocalDate from, LocalDate to, String period) {
        LocalDate today = LocalDate.now();
        LocalDate effectiveFrom = from == null ? today.minusDays(29) : from;
        LocalDate effectiveTo = to == null ? today : to;
        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new ValidationException("Start date must be before end date");
        }
        String effectivePeriod = period == null ? "DAY" : period.toUpperCase();
        if (!effectivePeriod.equals("DAY") && !effectivePeriod.equals("WEEK") && !effectivePeriod.equals("MONTH")) {
            throw new ValidationException("Period must be DAY, WEEK or MONTH");
        }

        long days = ChronoUnit.DAYS.between(effectiveFrom, effectiveTo) + 1;
        LocalDate previousTo = effectiveFrom.minusDays(1);
        LocalDate previousFrom = previousTo.minusDays(days - 1);

        try {
            long total = usageDAO.totalSeconds(userId, effectiveFrom, effectiveTo);
            long previous = usageDAO.totalSeconds(userId, previousFrom, previousTo);
            return new UsageStatistics(effectiveFrom, effectiveTo, total, previous,
                    usageDAO.totalByApplication(userId, effectiveFrom, effectiveTo),
                    usageDAO.totalByPeriod(userId, effectiveFrom, effectiveTo, effectivePeriod));
        } catch (SQLException e) {
            throw new DataAccessException("Could not load usage statistics", e);
        }
    }

    public long totalSeconds(long userId, LocalDate from, LocalDate to) {
        try {
            return usageDAO.totalSeconds(userId, from, to);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load usage totals", e);
        }
    }
}
