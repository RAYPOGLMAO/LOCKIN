package com.lockin.model;

import java.time.LocalDate;

public record UsageBucket(LocalDate periodStart, long totalSeconds) {
}
