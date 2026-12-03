package com.lockin.service;

import com.lockin.dao.HabitDAO;
import com.lockin.dao.HabitLogDAO;
import com.lockin.model.Habit;
import com.lockin.model.HabitLog;
import com.lockin.model.HabitStatistics;
import com.lockin.model.enums.HabitLogStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HabitLogServiceTest {

    @Test
    void statisticsCountsStatusesAndStreaks() throws Exception {
        HabitDAO habitDAO = mock(HabitDAO.class);
        HabitLogDAO habitLogDAO = mock(HabitLogDAO.class);

        Habit habit = new Habit(1L, "Read", null);
        habit.setId(1L);
        when(habitDAO.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(habit));

        LocalDate today = LocalDate.now();
        when(habitLogDAO.findByHabitId(anyLong(), org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.isNull())).thenReturn(List.of(
                log(1L, today, HabitLogStatus.COMPLETED),
                log(1L, today.minusDays(1), HabitLogStatus.PARTIAL),
                log(1L, today.minusDays(2), HabitLogStatus.FAILED)));

        HabitStatistics statistics = new HabitLogService(habitDAO, habitLogDAO).statistics(1L, 1L);

        assertEquals(3, statistics.totalLogs());
        assertEquals(1, statistics.completedLogs());
        assertEquals(1, statistics.partialLogs());
        assertEquals(1, statistics.failedLogs());
        assertEquals(2, statistics.currentStreak());
        assertEquals(2, statistics.longestStreak());
    }

    private static HabitLog log(long habitId, LocalDate date, HabitLogStatus status) {
        HabitLog log = new HabitLog();
        log.setHabitId(habitId);
        log.setLogDate(date);
        log.setStatus(status);
        return log;
    }
}
