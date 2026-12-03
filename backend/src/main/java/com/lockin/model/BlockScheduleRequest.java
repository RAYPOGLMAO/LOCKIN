package com.lockin.model;

import java.time.LocalTime;

public record BlockScheduleRequest(
        LocalTime startTime,
        LocalTime endTime,
        String daysOfWeek,
        Boolean enabled) {
}
