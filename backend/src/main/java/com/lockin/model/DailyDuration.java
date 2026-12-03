package com.lockin.model;

import java.time.LocalDate;

public record DailyDuration(LocalDate date, long seconds) {
}
