package com.lockin.model;

import java.time.LocalTime;

public class BlockSchedule {

    private long id;
    private long blockRuleId;
    private LocalTime startTime;
    private LocalTime endTime;
    private String daysOfWeek;
    private boolean enabled;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getBlockRuleId() {
        return blockRuleId;
    }

    public void setBlockRuleId(long blockRuleId) {
        this.blockRuleId = blockRuleId;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getDaysOfWeek() {
        return daysOfWeek;
    }

    public void setDaysOfWeek(String daysOfWeek) {
        this.daysOfWeek = daysOfWeek;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
