package com.lockin.model;

import com.lockin.model.enums.FocusStatus;

import java.time.LocalDateTime;

public record FocusRequest(
        LocalDateTime startTime,
        LocalDateTime endTime,
        Long durationSeconds,
        FocusStatus status) {
}
