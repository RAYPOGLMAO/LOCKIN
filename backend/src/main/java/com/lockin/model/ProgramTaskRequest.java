package com.lockin.model;

public record ProgramTaskRequest(
        String title,
        String description,
        Integer dayNumber) {
}
