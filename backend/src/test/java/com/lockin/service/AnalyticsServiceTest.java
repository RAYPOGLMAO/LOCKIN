package com.lockin.service;

import com.lockin.dao.EnrollmentDAO;
import com.lockin.dao.GoalDAO;
import com.lockin.dao.HabitLogDAO;
import com.lockin.model.Enrollment;
import com.lockin.model.FocusStatistics;
import com.lockin.model.Goal;
import com.lockin.model.Habit;
import com.lockin.model.enums.EnrollmentStatus;
import com.lockin.model.enums.GoalStatus;
import com.lockin.model.enums.HabitStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AnalyticsServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void dashboardAggregatesAllModules() throws Exception {
        HabitService habitService = mock(HabitService.class);
        HabitLogService habitLogService = mock(HabitLogService.class);
        HabitLogDAO habitLogDAO = mock(HabitLogDAO.class);
        GoalDAO goalDAO = mock(GoalDAO.class);
        EnrollmentDAO enrollmentDAO = mock(EnrollmentDAO.class);
        FocusService focusService = mock(FocusService.class);
        UsageService usageService = mock(UsageService.class);

        Habit habit = new Habit(1L, "Read", null);
        habit.setId(1L);
        habit.setStatus(HabitStatus.ACTIVE);
        Goal goal = new Goal();
        goal.setStatus(GoalStatus.ACTIVE);
        Enrollment enrollment = new Enrollment();
        enrollment.setId(5L);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);

        when(habitService.list(1L)).thenReturn(List.of(habit));
        when(habitLogDAO.countByUserIdAndDate(eq(1L), any(LocalDate.class))).thenReturn(1L);
        when(focusService.statistics(1L)).thenReturn(new FocusStatistics(0, 0, 0, 0, 0, 0, 0, List.of()));
        when(goalDAO.findByUserId(1L)).thenReturn(List.of(goal));
        when(enrollmentDAO.findByUserId(1L)).thenReturn(List.of(enrollment));
        when(enrollmentDAO.countCompletedTasks(5L)).thenReturn(3);
        when(usageService.totalSeconds(eq(1L), any(LocalDate.class), any(LocalDate.class))).thenReturn(90L);

        AnalyticsService service = new AnalyticsService(habitService, habitLogService, habitLogDAO,
                goalDAO, enrollmentDAO, focusService, usageService);
        Map<String, Object> dashboard = service.dashboard(1L);

        Map<String, Object> habits = (Map<String, Object>) dashboard.get("habits");
        Map<String, Object> programs = (Map<String, Object>) dashboard.get("programs");
        assertEquals(1, habits.get("total"));
        assertEquals(100.0, habits.get("todayCompletionRate"));
        assertEquals(1L, programs.get("activeEnrollments"));
        assertEquals(3L, programs.get("completedTasks"));
    }
}
