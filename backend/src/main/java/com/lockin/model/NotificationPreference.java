package com.lockin.model;

import java.time.LocalDateTime;

public class NotificationPreference {

    private long userId;
    private boolean habitReminders;
    private boolean focusReminders;
    private boolean programReminders;
    private LocalDateTime updatedAt;

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public boolean isHabitReminders() {
        return habitReminders;
    }

    public void setHabitReminders(boolean habitReminders) {
        this.habitReminders = habitReminders;
    }

    public boolean isFocusReminders() {
        return focusReminders;
    }

    public void setFocusReminders(boolean focusReminders) {
        this.focusReminders = focusReminders;
    }

    public boolean isProgramReminders() {
        return programReminders;
    }

    public void setProgramReminders(boolean programReminders) {
        this.programReminders = programReminders;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
