package com.lockin.service;

import com.lockin.dao.BlockRuleDAO;
import com.lockin.exception.ValidationException;
import com.lockin.model.BlockRule;
import com.lockin.model.BlockSchedule;
import com.lockin.model.BlockScheduleRequest;
import com.lockin.model.RestrictionRequest;
import com.lockin.model.enums.RestrictionType;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RestrictionServiceTest {

    @Test
    void scheduledRuleRequiresSchedule() throws Exception {
        RestrictionService service = new RestrictionService(mock(BlockRuleDAO.class));

        assertThrows(ValidationException.class, () -> service.create(1L,
                new RestrictionRequest("com.example", RestrictionType.SCHEDULED, null, true, null)));
    }

    @Test
    void dailyLimitRequiresPositiveLimit() throws Exception {
        RestrictionService service = new RestrictionService(mock(BlockRuleDAO.class));

        assertThrows(ValidationException.class, () -> service.create(1L,
                new RestrictionRequest("com.example", RestrictionType.DAILY_LIMIT, 0, true, null)));
    }

    @Test
    void scheduleIsNormalizedAndPersisted() throws Exception {
        BlockRuleDAO dao = mock(BlockRuleDAO.class);
        when(dao.create(any(BlockRule.class), anyList())).thenAnswer(invocation -> {
            BlockRule rule = invocation.getArgument(0);
            rule.setId(4L);
            rule.setSchedules(invocation.getArgument(1));
            return rule;
        });

        RestrictionService service = new RestrictionService(dao);
        BlockRule rule = service.create(1L, new RestrictionRequest("com.example",
                RestrictionType.SCHEDULED, null, true,
                List.of(new BlockScheduleRequest(LocalTime.of(9, 0), LocalTime.of(17, 0),
                        "mon,tue", true))));

        assertEquals(4L, rule.getId());
        assertEquals(1, rule.getSchedules().size());
        BlockSchedule schedule = rule.getSchedules().get(0);
        assertEquals("MON,TUE", schedule.getDaysOfWeek());
    }
}
