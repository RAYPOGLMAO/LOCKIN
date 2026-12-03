package com.lockin.model;

import com.lockin.model.enums.HabitStatus;
import com.lockin.model.enums.HabitType;
import com.lockin.model.enums.TargetFrequency;

import java.math.BigDecimal;
import java.time.LocalDate;

public record HabitRequest(
        String name,
        String description,
        String category,
        HabitType habitType,
        BigDecimal targetValue,
        String targetUnit,
        TargetFrequency targetFrequency,
        LocalDate startDate,
        HabitStatus status) {
}
