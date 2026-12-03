package com.lockin.service;

import com.lockin.dao.NotificationDAO;
import com.lockin.model.NotificationPreference;
import com.lockin.model.NotificationPreferenceRequest;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    @Test
    void missingPreferenceReturnsDefaults() throws Exception {
        NotificationDAO dao = mock(NotificationDAO.class);
        when(dao.findPreferenceByUserId(4L)).thenReturn(Optional.empty());

        NotificationPreference preference = new NotificationService(dao).getPreferences(4L);

        assertTrue(preference.isHabitReminders());
        assertTrue(preference.isFocusReminders());
        assertTrue(preference.isProgramReminders());
    }

    @Test
    void updateOnlyChangesProvidedFlags() throws Exception {
        NotificationDAO dao = mock(NotificationDAO.class);
        NotificationPreference existing = new NotificationPreference();
        existing.setUserId(4L);
        existing.setHabitReminders(true);
        existing.setFocusReminders(true);
        existing.setProgramReminders(true);
        when(dao.findPreferenceByUserId(4L)).thenReturn(Optional.of(existing));
        when(dao.upsertPreference(any(NotificationPreference.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        NotificationPreference updated = new NotificationService(dao)
                .updatePreferences(4L, new NotificationPreferenceRequest(false, null, null));

        assertFalse(updated.isHabitReminders());
        assertTrue(updated.isFocusReminders());
        assertTrue(updated.isProgramReminders());
    }
}
