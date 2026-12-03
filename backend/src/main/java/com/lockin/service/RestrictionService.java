package com.lockin.service;

import com.lockin.dao.BlockRuleDAO;
import com.lockin.dao.impl.BlockRuleDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.BlockRule;
import com.lockin.model.BlockSchedule;
import com.lockin.model.BlockScheduleRequest;
import com.lockin.model.RestrictionRequest;
import com.lockin.model.enums.RestrictionType;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class RestrictionService {

    private static final Pattern DAYS_PATTERN =
            Pattern.compile("^(MON|TUE|WED|THU|FRI|SAT|SUN)(,(MON|TUE|WED|THU|FRI|SAT|SUN))*$");

    private final BlockRuleDAO blockRuleDAO;

    public RestrictionService() {
        this(new BlockRuleDAOImpl());
    }

    public RestrictionService(BlockRuleDAO blockRuleDAO) {
        this.blockRuleDAO = blockRuleDAO;
    }

    public List<BlockRule> list(long userId) {
        try {
            return blockRuleDAO.findByUserId(userId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not list restriction rules", e);
        }
    }

    public BlockRule get(long userId, long ruleId) {
        try {
            return blockRuleDAO.findByIdAndUserId(ruleId, userId)
                    .orElseThrow(() -> new NotFoundException("Restriction rule not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not load restriction rule", e);
        }
    }

    public BlockRule create(long userId, RestrictionRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        BlockRule rule = new BlockRule();
        rule.setUserId(userId);
        rule.setApplicationIdentifier(ValidationUtil.required(request.applicationIdentifier(),
                "Application identifier", 255));
        if (request.restrictionType() == null) {
            throw new ValidationException("Restriction type is required");
        }
        rule.setRestrictionType(request.restrictionType());
        rule.setDailyLimitMinutes(ValidationUtil.optionalIntInRange(request.dailyLimitMinutes(),
                "Daily limit minutes", 0, 1440));
        rule.setEnabled(request.enabled() == null || request.enabled());

        List<BlockSchedule> schedules = toSchedules(request.schedules());
        validateRule(rule, schedules);

        try {
            return blockRuleDAO.create(rule, schedules);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create restriction rule", e);
        }
    }

    public BlockRule update(long userId, long ruleId, RestrictionRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        BlockRule rule = get(userId, ruleId);

        if (request.applicationIdentifier() != null) {
            rule.setApplicationIdentifier(ValidationUtil.required(request.applicationIdentifier(),
                    "Application identifier", 255));
        }
        if (request.restrictionType() != null) {
            rule.setRestrictionType(request.restrictionType());
        }
        if (request.dailyLimitMinutes() != null) {
            rule.setDailyLimitMinutes(ValidationUtil.optionalIntInRange(request.dailyLimitMinutes(),
                    "Daily limit minutes", 0, 1440));
        }
        if (request.enabled() != null) {
            rule.setEnabled(request.enabled());
        }

        boolean replaceSchedules = request.schedules() != null;
        List<BlockSchedule> schedules = replaceSchedules ? toSchedules(request.schedules()) : List.of();
        if (replaceSchedules) {
            rule.setSchedules(schedules);
        }
        validateRule(rule, rule.getSchedules());

        try {
            if (!blockRuleDAO.update(rule, schedules, replaceSchedules)) {
                throw new NotFoundException("Restriction rule not found");
            }
            return get(userId, ruleId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update restriction rule", e);
        }
    }

    public void delete(long userId, long ruleId) {
        try {
            if (!blockRuleDAO.delete(ruleId, userId)) {
                throw new NotFoundException("Restriction rule not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete restriction rule", e);
        }
    }

    private static void validateRule(BlockRule rule, List<BlockSchedule> schedules) {
        if (rule.getRestrictionType() == RestrictionType.DAILY_LIMIT) {
            if (rule.getDailyLimitMinutes() == null || rule.getDailyLimitMinutes() <= 0) {
                throw new ValidationException("A positive daily limit is required for usage-based restrictions");
            }
        }
        if (rule.getRestrictionType() == RestrictionType.SCHEDULED
                && (schedules == null || schedules.isEmpty())) {
            throw new ValidationException("At least one schedule is required for scheduled restrictions");
        }
    }

    private static List<BlockSchedule> toSchedules(List<BlockScheduleRequest> requests) {
        List<BlockSchedule> schedules = new ArrayList<>();
        if (requests == null) {
            return schedules;
        }
        for (BlockScheduleRequest request : requests) {
            if (request == null || request.startTime() == null || request.endTime() == null) {
                throw new ValidationException("Schedule start and end times are required");
            }
            if (request.startTime().equals(request.endTime())) {
                throw new ValidationException("Schedule start and end times must differ");
            }
            String days = ValidationUtil.required(request.daysOfWeek(), "Days of week", 40).toUpperCase();
            if (!DAYS_PATTERN.matcher(days).matches()) {
                throw new ValidationException("Days of week must be a comma-separated list of MON..SUN");
            }
            BlockSchedule schedule = new BlockSchedule();
            schedule.setStartTime(request.startTime());
            schedule.setEndTime(request.endTime());
            schedule.setDaysOfWeek(days);
            schedule.setEnabled(request.enabled() == null || request.enabled());
            schedules.add(schedule);
        }
        return schedules;
    }
}
