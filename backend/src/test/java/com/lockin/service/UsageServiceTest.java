package com.lockin.service;

import com.lockin.dao.UsageDAO;
import com.lockin.exception.ValidationException;
import com.lockin.model.AppUsageSummary;
import com.lockin.model.UsageBucket;
import com.lockin.model.UsageRecord;
import com.lockin.model.UsageRequest;
import com.lockin.model.UsageStatistics;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UsageServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void recordAssignsAuthenticatedUser() throws Exception {
        UsageDAO dao = mock(UsageDAO.class);
        UsageService service = new UsageService(dao);

        service.record(12L, List.of(new UsageRequest("com.app", LocalDate.of(2026, 1, 1), 120)));

        ArgumentCaptor<List<UsageRecord>> captor = ArgumentCaptor.forClass(List.class);
        verify(dao).createAll(captor.capture());
        UsageRecord record = captor.getValue().get(0);
        assertEquals(12L, record.getUserId());
        assertEquals("com.app", record.getApplicationIdentifier());
        assertEquals(120, record.getUsageDurationSeconds());
    }

    @Test
    void emptyBatchIsRejected() {
        UsageService service = new UsageService(mock(UsageDAO.class));

        assertThrows(ValidationException.class, () -> service.record(1L, List.of()));
    }

    @Test
    void statisticsComputesPreviousPeriod() throws Exception {
        UsageDAO dao = mock(UsageDAO.class);
        LocalDate from = LocalDate.of(2026, 1, 10);
        LocalDate to = LocalDate.of(2026, 1, 12);
        when(dao.totalSeconds(1L, from, to)).thenReturn(300L);
        when(dao.totalSeconds(1L, LocalDate.of(2026, 1, 7), LocalDate.of(2026, 1, 9))).thenReturn(150L);
        when(dao.totalByApplication(1L, from, to))
                .thenReturn(List.of(new AppUsageSummary("com.app", 300L)));
        when(dao.totalByPeriod(1L, from, to, "DAY"))
                .thenReturn(List.of(new UsageBucket(from, 300L)));

        UsageStatistics statistics = new UsageService(dao).statistics(1L, from, to, "day");

        assertEquals(300L, statistics.totalSeconds());
        assertEquals(150L, statistics.previousPeriodSeconds());
        assertEquals(1, statistics.byApplication().size());
        assertEquals(1, statistics.buckets().size());
    }
}
