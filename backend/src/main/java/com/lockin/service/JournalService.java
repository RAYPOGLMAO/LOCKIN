package com.lockin.service;

import com.lockin.dao.HabitDAO;
import com.lockin.dao.JournalDAO;
import com.lockin.dao.impl.HabitDAOImpl;
import com.lockin.dao.impl.JournalDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.JournalEntry;
import com.lockin.model.JournalRequest;
import com.lockin.model.PageResult;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class JournalService {

    private final JournalDAO journalDAO;
    private final HabitDAO habitDAO;

    public JournalService() {
        this(new JournalDAOImpl(), new HabitDAOImpl());
    }

    public JournalService(JournalDAO journalDAO, HabitDAO habitDAO) {
        this.journalDAO = journalDAO;
        this.habitDAO = habitDAO;
    }

    public JournalEntry create(long userId, JournalRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        JournalEntry entry = new JournalEntry();
        entry.setUserId(userId);
        entry.setHabitId(validateHabit(userId, request.habitId()));
        entry.setTrigger(ValidationUtil.optional(request.trigger(), "Trigger", 100));
        entry.setIntensity(ValidationUtil.requiredIntInRange(request.intensity(),
                "Urge intensity", 1, 10));
        entry.setMood(ValidationUtil.optional(request.mood(), "Mood", 50));
        entry.setNotes(ValidationUtil.optional(request.notes(), "Notes", 2000));
        entry.setOutcome(ValidationUtil.optional(request.outcome(), "Outcome", 50));

        try {
            return journalDAO.create(entry);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create journal entry", e);
        }
    }

    public JournalEntry get(long userId, long entryId) {
        try {
            return journalDAO.findByIdAndUserId(entryId, userId)
                    .orElseThrow(() -> new NotFoundException("Journal entry not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not load journal entry", e);
        }
    }

    public PageResult<JournalEntry> list(long userId, Long habitId, LocalDate from, LocalDate to,
                                         int page, int size) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("Start date must be before end date");
        }
        if (habitId != null) {
            validateHabit(userId, habitId);
        }
        int offset = (page - 1) * size;
        try {
            List<JournalEntry> entries = journalDAO.findByUserId(userId, habitId, from, to, size, offset);
            long total = journalDAO.countByUserId(userId, habitId, from, to);
            return new PageResult<>(entries, page, size, total);
        } catch (SQLException e) {
            throw new DataAccessException("Could not list journal entries", e);
        }
    }

    public JournalEntry update(long userId, long entryId, JournalRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        JournalEntry entry = get(userId, entryId);

        if (request.habitId() != null) {
            entry.setHabitId(validateHabit(userId, request.habitId()));
        }
        if (request.trigger() != null) {
            entry.setTrigger(ValidationUtil.optional(request.trigger(), "Trigger", 100));
        }
        if (request.intensity() != null) {
            entry.setIntensity(ValidationUtil.requiredIntInRange(request.intensity(),
                    "Urge intensity", 1, 10));
        }
        if (request.mood() != null) {
            entry.setMood(ValidationUtil.optional(request.mood(), "Mood", 50));
        }
        if (request.notes() != null) {
            entry.setNotes(ValidationUtil.optional(request.notes(), "Notes", 2000));
        }
        if (request.outcome() != null) {
            entry.setOutcome(ValidationUtil.optional(request.outcome(), "Outcome", 50));
        }

        try {
            if (!journalDAO.update(entry)) {
                throw new NotFoundException("Journal entry not found");
            }
            return get(userId, entryId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update journal entry", e);
        }
    }

    public void delete(long userId, long entryId) {
        try {
            if (!journalDAO.delete(entryId, userId)) {
                throw new NotFoundException("Journal entry not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete journal entry", e);
        }
    }

    private Long validateHabit(long userId, Long habitId) {
        if (habitId == null) {
            return null;
        }
        ValidationUtil.requiredPositiveId(habitId, "Habit id");
        try {
            if (habitDAO.findByIdAndUserId(habitId, userId).isEmpty()) {
                throw new NotFoundException("Habit not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load habit", e);
        }
        return habitId;
    }
}
