package com.lockin.model;

public record NotificationPreferenceRequest(
        Boolean habitReminders,
        Boolean focusReminders,
        Boolean programReminders) {
}
