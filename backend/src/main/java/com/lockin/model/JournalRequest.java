package com.lockin.model;

public record JournalRequest(
        Long habitId,
        String trigger,
        Integer intensity,
        String mood,
        String notes,
        String outcome) {
}
