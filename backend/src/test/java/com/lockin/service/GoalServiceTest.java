package com.lockin.service;

import com.lockin.dao.GoalDAO;
import com.lockin.dao.HabitDAO;
import com.lockin.exception.NotFoundException;
import com.lockin.model.Goal;
import com.lockin.model.GoalRequest;
import com.lockin.model.Habit;
import com.lockin.model.enums.GoalStatus;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GoalServiceTest {

    @Test
    void createValidatesLinkedHabitOwnership() throws Exception {
        GoalDAO goalDAO = mock(GoalDAO.class);
        HabitDAO habitDAO = mock(HabitDAO.class);
        when(habitDAO.findByIdAndUserId(5L, 1L))
                .thenReturn(Optional.of(new Habit(1L, "Read", null)));

        when(goalDAO.create(any(Goal.class))).thenAnswer(invocation -> {
            Goal goal = invocation.getArgument(0);
            goal.setId(9L);
            return goal;
        });

        GoalService service = new GoalService(goalDAO, habitDAO);
        Goal goal = service.create(1L, new GoalRequest("Read more", null, 5L, null, null, null));

        assertEquals(9L, goal.getId());
        assertEquals(GoalStatus.ACTIVE, goal.getStatus());
        assertEquals(0, goal.getProgressPercent());
        assertEquals(5L, goal.getHabitId());
    }

    @Test
    void createRejectsHabitOwnedByAnotherUser() throws Exception {
        GoalDAO goalDAO = mock(GoalDAO.class);
        HabitDAO habitDAO = mock(HabitDAO.class);
        when(habitDAO.findByIdAndUserId(5L, 1L)).thenReturn(Optional.empty());

        GoalService service = new GoalService(goalDAO, habitDAO);

        assertThrows(NotFoundException.class, () -> service.create(1L,
                new GoalRequest("Read more", null, 5L, null, null, null)));
    }
}
