package com.lockin.model;

import com.lockin.model.enums.HabitLogStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record HabitLogRequest(
        LocalDate logDate,
        HabitLogStatus status,
        BigDecimal quantity,
        String notes) {
}
