package com.lockin.service;

import com.lockin.dao.FocusSessionDAO;
import com.lockin.exception.ValidationException;
import com.lockin.model.FocusRequest;
import com.lockin.model.FocusSession;
import com.lockin.model.enums.FocusStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FocusServiceTest {

    @Test
    void endTimeDerivesDurationAndCompletedStatus() throws Exception {
        FocusSessionDAO dao = mock(FocusSessionDAO.class);
        when(dao.create(any(FocusSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FocusService service = new FocusService(dao);
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 10, 0);
        FocusSession session = service.create(1L, new FocusRequest(start, start.plusMinutes(25), null, null));

        assertEquals(FocusStatus.COMPLETED, session.getStatus());
        assertEquals(1500L, session.getDurationSeconds());
    }

    @Test
    void completedSessionWithoutEndTimeGetsOne() throws Exception {
        FocusSessionDAO dao = mock(FocusSessionDAO.class);
        when(dao.create(any(FocusSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FocusService service = new FocusService(dao);
        FocusSession session = service.create(1L, new FocusRequest(
                LocalDateTime.of(2026, 1, 1, 10, 0), null, 600L, FocusStatus.COMPLETED));

        assertNotNull(session.getEndTime());
        assertEquals(600L, session.getDurationSeconds());
    }

    @Test
    void endTimeBeforeStartTimeIsRejected() {
        FocusService service = new FocusService(mock(FocusSessionDAO.class));
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 10, 0);

        assertThrows(ValidationException.class,
                () -> service.create(1L, new FocusRequest(start, start.minusMinutes(1), null, null)));
    }
}
