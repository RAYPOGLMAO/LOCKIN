package com.lockin.model;

import java.util.List;

public record ProgramRequest(
        String title,
        String description,
        Integer durationDays,
        List<ProgramTaskRequest> tasks) {
}
