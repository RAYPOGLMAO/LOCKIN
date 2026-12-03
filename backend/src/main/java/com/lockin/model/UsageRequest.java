package com.lockin.model;

import java.time.LocalDate;

public record UsageRequest(
        String applicationIdentifier,
        LocalDate usageDate,
        Integer usageDurationSeconds) {
}
