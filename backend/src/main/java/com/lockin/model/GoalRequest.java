package com.lockin.model;

import com.lockin.model.enums.GoalStatus;

import java.time.LocalDate;

public record GoalRequest(
        String title,
        String description,
        Long habitId,
        LocalDate deadline,
        GoalStatus status,
        Integer progressPercent) {
}
