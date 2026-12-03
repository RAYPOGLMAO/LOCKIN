package com.lockin.model;

import java.time.LocalDate;
import java.util.List;

public record FocusStatistics(
        long totalSessions,
        long completedSessions,
        long todaySeconds,
        long weekSeconds,
        long lastWeekSeconds,
        long monthSeconds,
        double averageSessionSeconds,
        List<DailyDuration> last30Days) {
}
