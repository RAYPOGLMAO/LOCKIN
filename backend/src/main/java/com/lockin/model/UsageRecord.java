package com.lockin.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class UsageRecord {

    private long id;
    private long userId;
    private String applicationIdentifier;
    private LocalDate usageDate;
    private int usageDurationSeconds;
    private LocalDateTime createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getApplicationIdentifier() {
        return applicationIdentifier;
    }

    public void setApplicationIdentifier(String applicationIdentifier) {
        this.applicationIdentifier = applicationIdentifier;
    }

    public LocalDate getUsageDate() {
        return usageDate;
    }

    public void setUsageDate(LocalDate usageDate) {
        this.usageDate = usageDate;
    }

    public int getUsageDurationSeconds() {
        return usageDurationSeconds;
    }

    public void setUsageDurationSeconds(int usageDurationSeconds) {
        this.usageDurationSeconds = usageDurationSeconds;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
