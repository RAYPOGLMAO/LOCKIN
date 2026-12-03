package com.lockin.service;

import com.lockin.dao.HabitDAO;
import com.lockin.dao.HabitLogDAO;
import com.lockin.dao.impl.HabitDAOImpl;
import com.lockin.dao.impl.HabitLogDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.Habit;
import com.lockin.model.HabitLog;
import com.lockin.model.HabitLogRequest;
import com.lockin.model.HabitStatistics;
import com.lockin.model.enums.HabitLogStatus;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public class HabitLogService {

    private final HabitDAO habitDAO;
    private final HabitLogDAO habitLogDAO;

    public HabitLogService() {
        this(new HabitDAOImpl(), new HabitLogDAOImpl());
    }

    public HabitLogService(HabitDAO habitDAO, HabitLogDAO habitLogDAO) {
        this.habitDAO = habitDAO;
        this.habitLogDAO = habitLogDAO;
    }

    public HabitLog record(long userId, long habitId, HabitLogRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        Habit habit = getHabit(userId, habitId);

        HabitLog log = new HabitLog();
        log.setHabitId(habitId);
        log.setLogDate(request.logDate() == null ? LocalDate.now() : request.logDate());
        log.setStatus(request.status() == null ? HabitLogStatus.COMPLETED : request.status());
        log.setQuantity(ValidationUtil.optionalNonNegative(request.quantity(), "Quantity"));
        log.setNotes(ValidationUtil.optional(request.notes(), "Notes", 2000));

        try {
            HabitLog saved = habitLogDAO.upsert(log);
            if (log.getLogDate().equals(LocalDate.now())) {
                boolean completed = saved.getStatus() == HabitLogStatus.COMPLETED
                        || saved.getStatus() == HabitLogStatus.PARTIAL;
                if (habit.isCompleted() != completed) {
                    habit.setCompleted(completed);
                    habitDAO.update(habit);
                }
            }
            return saved;
        } catch (SQLException e) {
            throw new DataAccessException("Could not save habit log", e);
        }
    }

    public List<HabitLog> list(long userId, long habitId, LocalDate from, LocalDate to) {
        getHabit(userId, habitId);
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("Start date must be before end date");
        }
        try {
            return habitLogDAO.findByHabitId(habitId, from, to);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load habit history", e);
        }
    }

    public HabitStatistics statistics(long userId, long habitId) {
        Habit habit = getHabit(userId, habitId);
        List<HabitLog> logs;
        try {
            logs = habitLogDAO.findByHabitId(habitId, null, null);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load habit statistics", e);
        }

        Map<HabitLogStatus, Long> counts = new EnumMap<>(HabitLogStatus.class);
        for (HabitLogStatus status : HabitLogStatus.values()) {
            counts.put(status, 0L);
        }
        TreeSet<LocalDate> successfulDates = new TreeSet<>();
        LocalDate lastLogDate = null;
        for (HabitLog log : logs) {
            counts.merge(log.getStatus(), 1L, Long::sum);
            if (log.getStatus() == HabitLogStatus.COMPLETED || log.getStatus() == HabitLogStatus.PARTIAL) {
                successfulDates.add(log.getLogDate());
            }
            if (lastLogDate == null || log.getLogDate().isAfter(lastLogDate)) {
                lastLogDate = log.getLogDate();
            }
        }

        long total = logs.size();
        long completed = counts.get(HabitLogStatus.COMPLETED);
        long failed = counts.get(HabitLogStatus.FAILED);
        long skipped = counts.get(HabitLogStatus.SKIPPED);
        long partial = counts.get(HabitLogStatus.PARTIAL);
        double completionRate = total == 0 ? 0.0 : Math.round(completed * 10000.0 / total) / 100.0;

        return new HabitStatistics(habitId, habit.getName(), total, completed, failed, skipped, partial,
                currentStreak(successfulDates), longestStreak(successfulDates), completionRate, lastLogDate);
    }

    private Habit getHabit(long userId, long habitId) {
        try {
            return habitDAO.findByIdAndUserId(habitId, userId)
                    .orElseThrow(() -> new NotFoundException("Habit not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not load habit", e);
        }
    }

    private static int currentStreak(TreeSet<LocalDate> dates) {
        if (dates.isEmpty()) {
            return 0;
        }
        LocalDate cursor = LocalDate.now();
        if (!dates.contains(cursor)) {
            cursor = cursor.minusDays(1);
        }
        int streak = 0;
        while (dates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private static int longestStreak(TreeSet<LocalDate> dates) {
        int longest = 0;
        int current = 0;
        LocalDate previous = null;
        for (LocalDate date : dates) {
            if (previous != null && date.equals(previous.plusDays(1))) {
                current++;
            } else {
                current = 1;
            }
            longest = Math.max(longest, current);
            previous = date;
        }
        return longest;
    }
}
