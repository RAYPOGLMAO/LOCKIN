package com.lockin.model;

import com.lockin.model.enums.RestrictionType;

import java.util.List;

public record RestrictionRequest(
        String applicationIdentifier,
        RestrictionType restrictionType,
        Integer dailyLimitMinutes,
        Boolean enabled,
        List<BlockScheduleRequest> schedules) {
}
