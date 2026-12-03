package com.lockin.service;

import com.lockin.dao.HabitDAO;
import com.lockin.dao.JournalDAO;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.Habit;
import com.lockin.model.JournalEntry;
import com.lockin.model.JournalRequest;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JournalServiceTest {

    @Test
    void createStoresEntryForOwnedHabit() throws Exception {
        JournalDAO journalDAO = mock(JournalDAO.class);
        HabitDAO habitDAO = mock(HabitDAO.class);
        when(habitDAO.findByIdAndUserId(3L, 1L)).thenReturn(Optional.of(new Habit(1L, "Quit", null)));
        when(journalDAO.create(any(JournalEntry.class))).thenAnswer(invocation -> {
            JournalEntry entry = invocation.getArgument(0);
            entry.setId(8L);
            return entry;
        });

        JournalService service = new JournalService(journalDAO, habitDAO);
        JournalEntry entry = service.create(1L,
                new JournalRequest(3L, "stress", 7, "anxious", "note", "resisted"));

        assertEquals(8L, entry.getId());
        assertEquals(7, entry.getIntensity());
        assertEquals(3L, entry.getHabitId());
    }

    @Test
    void intensityMustBeBetweenOneAndTen() throws Exception {
        JournalService service = new JournalService(mock(JournalDAO.class), mock(HabitDAO.class));

        assertThrows(ValidationException.class,
                () -> service.create(1L, new JournalRequest(null, null, 11, null, null, null)));
    }

    @Test
    void habitFromAnotherUserIsRejected() throws Exception {
        JournalDAO journalDAO = mock(JournalDAO.class);
        HabitDAO habitDAO = mock(HabitDAO.class);
        when(habitDAO.findByIdAndUserId(3L, 1L)).thenReturn(Optional.empty());

        JournalService service = new JournalService(journalDAO, habitDAO);

        assertThrows(NotFoundException.class,
                () -> service.create(1L, new JournalRequest(3L, null, 5, null, null, null)));
    }
}
