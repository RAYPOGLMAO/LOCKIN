package com.lockin.model;

import java.time.LocalDate;

public record HabitStatistics(
        long habitId,
        String habitName,
        long totalLogs,
        long completedLogs,
        long failedLogs,
        long skippedLogs,
        long partialLogs,
        int currentStreak,
        int longestStreak,
        double completionRate,
        LocalDate lastLogDate) {
}
