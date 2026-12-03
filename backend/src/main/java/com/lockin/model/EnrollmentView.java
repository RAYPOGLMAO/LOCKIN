package com.lockin.model;

import com.lockin.model.enums.EnrollmentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record EnrollmentView(
        long id,
        long programId,
        String programTitle,
        LocalDate startDate,
        LocalDate endDate,
        EnrollmentStatus status,
        int totalTasks,
        int completedTasks,
        double progressPercent,
        List<Long> completedTaskIds,
        LocalDateTime createdAt) {
}
