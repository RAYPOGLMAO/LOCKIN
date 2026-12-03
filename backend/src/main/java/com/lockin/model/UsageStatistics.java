package com.lockin.model;

import java.time.LocalDate;
import java.util.List;

public record UsageStatistics(
        LocalDate from,
        LocalDate to,
        long totalSeconds,
        long previousPeriodSeconds,
        List<AppUsageSummary> byApplication,
        List<UsageBucket> buckets) {
}
