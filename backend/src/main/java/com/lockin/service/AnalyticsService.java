package com.lockin.service;

import com.lockin.dao.EnrollmentDAO;
import com.lockin.dao.GoalDAO;
import com.lockin.dao.HabitLogDAO;
import com.lockin.dao.impl.EnrollmentDAOImpl;
import com.lockin.dao.impl.GoalDAOImpl;
import com.lockin.dao.impl.HabitLogDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.model.Enrollment;
import com.lockin.model.FocusStatistics;
import com.lockin.model.Goal;
import com.lockin.model.Habit;
import com.lockin.model.HabitStatistics;
import com.lockin.model.UsageStatistics;
import com.lockin.model.enums.EnrollmentStatus;
import com.lockin.model.enums.GoalStatus;
import com.lockin.model.enums.HabitStatus;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsService {

    private final HabitService habitService;
    private final HabitLogService habitLogService;
    private final HabitLogDAO habitLogDAO;
    private final GoalDAO goalDAO;
    private final EnrollmentDAO enrollmentDAO;
    private final FocusService focusService;
    private final UsageService usageService;

    public AnalyticsService() {
        this(new HabitService(), new HabitLogService(), new HabitLogDAOImpl(), new GoalDAOImpl(),
                new EnrollmentDAOImpl(), new FocusService(), new UsageService());
    }

    public AnalyticsService(HabitService habitService, HabitLogService habitLogService,
                            HabitLogDAO habitLogDAO, GoalDAO goalDAO, EnrollmentDAO enrollmentDAO,
                            FocusService focusService, UsageService usageService) {
        this.habitService = habitService;
        this.habitLogService = habitLogService;
        this.habitLogDAO = habitLogDAO;
        this.goalDAO = goalDAO;
        this.enrollmentDAO = enrollmentDAO;
        this.focusService = focusService;
        this.usageService = usageService;
    }

    public Map<String, Object> dashboard(long userId) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);

        List<Habit> habits = habitService.list(userId);
        long activeHabits = habits.stream().filter(h -> h.getStatus() == HabitStatus.ACTIVE).count();
        long completedToday;
        try {
            completedToday = habitLogDAO.countByUserIdAndDate(userId, today);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load habit analytics", e);
        }

        FocusStatistics focus = focusService.statistics(userId);

        List<Goal> goals;
        List<Enrollment> enrollments;
        try {
            goals = goalDAO.findByUserId(userId);
            enrollments = enrollmentDAO.findByUserId(userId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load dashboard analytics", e);
        }
        long activeGoals = goals.stream().filter(g -> g.getStatus() == GoalStatus.ACTIVE).count();
        long completedGoals = goals.stream().filter(g -> g.getStatus() == GoalStatus.COMPLETED).count();
        long activeEnrollments = enrollments.stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE).count();
        long completedTasks = 0;
        for (Enrollment enrollment : enrollments) {
            try {
                completedTasks += enrollmentDAO.countCompletedTasks(enrollment.getId());
            } catch (SQLException e) {
                throw new DataAccessException("Could not load program analytics", e);
            }
        }

        Map<String, Object> habitSummary = new LinkedHashMap<>();
        habitSummary.put("total", habits.size());
        habitSummary.put("active", activeHabits);
        habitSummary.put("completedToday", completedToday);
        habitSummary.put("todayCompletionRate", activeHabits == 0 ? 0.0
                : round(completedToday * 100.0 / activeHabits));

        Map<String, Object> focusSummary = new LinkedHashMap<>();
        focusSummary.put("todaySeconds", focus.todaySeconds());
        focusSummary.put("weekSeconds", focus.weekSeconds());
        focusSummary.put("lastWeekSeconds", focus.lastWeekSeconds());

        Map<String, Object> usageSummary = new LinkedHashMap<>();
        usageSummary.put("todaySeconds", usageService.totalSeconds(userId, today, today));
        usageSummary.put("weekSeconds", usageService.totalSeconds(userId, weekStart, today));

        Map<String, Object> goalSummary = new LinkedHashMap<>();
        goalSummary.put("active", activeGoals);
        goalSummary.put("completed", completedGoals);

        Map<String, Object> programSummary = new LinkedHashMap<>();
        programSummary.put("activeEnrollments", activeEnrollments);
        programSummary.put("completedTasks", completedTasks);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedAt", LocalDateTime.now());
        result.put("habits", habitSummary);
        result.put("focus", focusSummary);
        result.put("usage", usageSummary);
        result.put("goals", goalSummary);
        result.put("programs", programSummary);
        return result;
    }

    public Map<String, Object> habitAnalytics(long userId) {
        List<Habit> habits = habitService.list(userId);
        List<Map<String, Object>> rows = new ArrayList<>();
        long totalLogs = 0;
        long completedLogs = 0;

        for (Habit habit : habits) {
            HabitStatistics stats = habitLogService.statistics(userId, habit.getId());
            totalLogs += stats.totalLogs();
            completedLogs += stats.completedLogs();

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("habitId", stats.habitId());
            row.put("name", stats.habitName());
            row.put("habitType", habit.getHabitType());
            row.put("status", habit.getStatus());
            row.put("totalLogs", stats.totalLogs());
            row.put("completedLogs", stats.completedLogs());
            row.put("partialLogs", stats.partialLogs());
            row.put("failedLogs", stats.failedLogs());
            row.put("skippedLogs", stats.skippedLogs());
            row.put("currentStreak", stats.currentStreak());
            row.put("longestStreak", stats.longestStreak());
            row.put("completionRate", stats.completionRate());
            row.put("lastLogDate", stats.lastLogDate());
            rows.add(row);
        }

        Map<String, Object> overall = new LinkedHashMap<>();
        overall.put("habitCount", habits.size());
        overall.put("totalLogs", totalLogs);
        overall.put("completedLogs", completedLogs);
        overall.put("completionRate", totalLogs == 0 ? 0.0 : round(completedLogs * 100.0 / totalLogs));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("overall", overall);
        result.put("habits", rows);
        return result;
    }

    public FocusStatistics focusAnalytics(long userId) {
        return focusService.statistics(userId);
    }

    public Map<String, Object> usageAnalytics(long userId) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate monthStart = today.withDayOfMonth(1);

        UsageStatistics last30Days = usageService.statistics(userId, today.minusDays(29), today, "DAY");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalTodaySeconds", usageService.totalSeconds(userId, today, today));
        result.put("totalWeekSeconds", usageService.totalSeconds(userId, weekStart, today));
        result.put("totalMonthSeconds", usageService.totalSeconds(userId, monthStart, today));
        result.put("topApplications", last30Days.byApplication());
        result.put("last30Days", last30Days.buckets());
        result.put("previous30DaysSeconds", last30Days.previousPeriodSeconds());
        return result;
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
