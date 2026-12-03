package com.lockin.model;

import com.lockin.model.enums.RestrictionType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BlockRule {

    private long id;
    private long userId;
    private String applicationIdentifier;
    private RestrictionType restrictionType;
    private Integer dailyLimitMinutes;
    private boolean enabled;
    private List<BlockSchedule> schedules = new ArrayList<>();
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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

    public RestrictionType getRestrictionType() {
        return restrictionType;
    }

    public void setRestrictionType(RestrictionType restrictionType) {
        this.restrictionType = restrictionType;
    }

    public Integer getDailyLimitMinutes() {
        return dailyLimitMinutes;
    }

    public void setDailyLimitMinutes(Integer dailyLimitMinutes) {
        this.dailyLimitMinutes = dailyLimitMinutes;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<BlockSchedule> getSchedules() {
        return schedules;
    }

    public void setSchedules(List<BlockSchedule> schedules) {
        this.schedules = schedules;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
