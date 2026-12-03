package com.lockin.service;

import com.lockin.dao.FocusSessionDAO;
import com.lockin.dao.impl.FocusSessionDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.DailyDuration;
import com.lockin.model.FocusRequest;
import com.lockin.model.FocusSession;
import com.lockin.model.FocusStatistics;
import com.lockin.model.enums.FocusStatus;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FocusService {

    private final FocusSessionDAO focusSessionDAO;

    public FocusService() {
        this(new FocusSessionDAOImpl());
    }

    public FocusService(FocusSessionDAO focusSessionDAO) {
        this.focusSessionDAO = focusSessionDAO;
    }

    public List<FocusSession> list(long userId, LocalDateTime from, LocalDateTime to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("Start time must be before end time");
        }
        try {
            return focusSessionDAO.findByUserId(userId, from, to);
        } catch (SQLException e) {
            throw new DataAccessException("Could not list focus sessions", e);
        }
    }

    public FocusSession get(long userId, long sessionId) {
        try {
            return focusSessionDAO.findByIdAndUserId(sessionId, userId)
                    .orElseThrow(() -> new NotFoundException("Focus session not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not load focus session", e);
        }
    }

    public FocusSession create(long userId, FocusRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        FocusSession session = new FocusSession();
        session.setUserId(userId);
        session.setStartTime(request.startTime() == null ? LocalDateTime.now() : request.startTime());
        session.setEndTime(request.endTime());
        session.setStatus(request.status() == null
                ? (request.endTime() == null ? FocusStatus.ACTIVE : FocusStatus.COMPLETED)
                : request.status());
        session.setDurationSeconds(request.durationSeconds());
        if (session.getStatus() == FocusStatus.COMPLETED && session.getEndTime() == null) {
            session.setEndTime(session.getDurationSeconds() == null
                    ? LocalDateTime.now()
                    : session.getStartTime().plusSeconds(session.getDurationSeconds()));
        }

        applyDerivedFields(session);

        try {
            return focusSessionDAO.create(session);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create focus session", e);
        }
    }

    public FocusSession update(long userId, long sessionId, FocusRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        FocusSession session = get(userId, sessionId);

        if (request.startTime() != null) {
            session.setStartTime(request.startTime());
        }
        if (request.endTime() != null) {
            session.setEndTime(request.endTime());
        }
        if (request.durationSeconds() != null) {
            session.setDurationSeconds(request.durationSeconds());
        }
        if (request.status() != null) {
            session.setStatus(request.status());
        }
        if (session.getStatus() == FocusStatus.COMPLETED && session.getEndTime() == null) {
            session.setEndTime(LocalDateTime.now());
        }

        applyDerivedFields(session);

        try {
            if (!focusSessionDAO.update(session)) {
                throw new NotFoundException("Focus session not found");
            }
            return get(userId, sessionId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update focus session", e);
        }
    }

    public FocusStatistics statistics(long userId) {
        List<FocusSession> sessions;
        try {
            sessions = focusSessionDAO.findByUserId(userId, null, null);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load focus statistics", e);
        }

        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime weekStart = today.with(DayOfWeek.MONDAY).atStartOfDay();
        LocalDateTime lastWeekStart = weekStart.minusWeeks(1);
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();

        long completedSessions = 0;
        long completedSeconds = 0;
        long todaySeconds = 0;
        long weekSeconds = 0;
        long lastWeekSeconds = 0;
        long monthSeconds = 0;
        Map<LocalDate, Long> daily = new LinkedHashMap<>();
        for (int i = 29; i >= 0; i--) {
            daily.put(today.minusDays(i), 0L);
        }

        for (FocusSession session : sessions) {
            long seconds = durationSeconds(session);
            if (session.getStatus() != FocusStatus.COMPLETED) {
                continue;
            }
            completedSessions++;
            completedSeconds += seconds;

            LocalDateTime start = session.getStartTime();
            if (start == null) {
                continue;
            }
            if (!start.isBefore(todayStart)) {
                todaySeconds += seconds;
            }
            if (!start.isBefore(weekStart)) {
                weekSeconds += seconds;
            } else if (!start.isBefore(lastWeekStart) && start.isBefore(weekStart)) {
                lastWeekSeconds += seconds;
            }
            if (!start.isBefore(monthStart)) {
                monthSeconds += seconds;
            }
            LocalDate date = start.toLocalDate();
            if (daily.containsKey(date)) {
                daily.merge(date, seconds, Long::sum);
            }
        }

        List<DailyDuration> last30Days = new ArrayList<>();
        daily.forEach((date, seconds) -> last30Days.add(new DailyDuration(date, seconds)));

        double average = completedSessions == 0 ? 0.0
                : Math.round(completedSeconds * 100.0 / completedSessions) / 100.0;

        return new FocusStatistics(sessions.size(), completedSessions, todaySeconds, weekSeconds,
                lastWeekSeconds, monthSeconds, average, last30Days);
    }

    private static void applyDerivedFields(FocusSession session) {
        if (session.getDurationSeconds() != null && session.getDurationSeconds() < 0) {
            throw new ValidationException("Duration must not be negative");
        }
        if (session.getEndTime() != null) {
            if (session.getEndTime().isBefore(session.getStartTime())) {
                throw new ValidationException("End time must be after start time");
            }
            if (session.getDurationSeconds() == null) {
                session.setDurationSeconds(Duration.between(session.getStartTime(),
                        session.getEndTime()).getSeconds());
            }
        }
    }

    private static long durationSeconds(FocusSession session) {
        if (session.getDurationSeconds() != null) {
            return session.getDurationSeconds();
        }
        if (session.getStartTime() != null && session.getEndTime() != null) {
            return Math.max(0, Duration.between(session.getStartTime(), session.getEndTime()).getSeconds());
        }
        return 0L;
    }
}
