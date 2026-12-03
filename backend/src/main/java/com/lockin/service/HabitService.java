package com.lockin.service;

import com.lockin.dao.HabitDAO;
import com.lockin.dao.impl.HabitDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.Habit;
import com.lockin.model.HabitRequest;
import com.lockin.model.enums.HabitStatus;
import com.lockin.model.enums.HabitType;
import com.lockin.model.enums.TargetFrequency;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class HabitService {

    private final HabitDAO habitDAO;

    public HabitService() {
        this(new HabitDAOImpl());
    }

    public HabitService(HabitDAO habitDAO) {
        this.habitDAO = habitDAO;
    }

    public List<Habit> list(long userId) {
        try {
            return habitDAO.findByUserId(userId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not list habits", e);
        }
    }

    public Habit get(long userId, long habitId) {
        try {
            return habitDAO.findByIdAndUserId(habitId, userId)
                    .orElseThrow(() -> new NotFoundException("Habit not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not load habit", e);
        }
    }

    public Habit create(long userId, HabitRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        Habit habit = new Habit(userId,
                ValidationUtil.required(request.name(), "Habit name", 100),
                ValidationUtil.optional(request.description(), "Description", 2000));
        habit.setCategory(ValidationUtil.optional(request.category(), "Category", 50));
        habit.setHabitType(request.habitType() == null ? HabitType.BUILD : request.habitType());
        habit.setTargetValue(ValidationUtil.optionalPositive(request.targetValue(), "Target value"));
        habit.setTargetUnit(ValidationUtil.optional(request.targetUnit(), "Target unit", 30));
        habit.setTargetFrequency(request.targetFrequency() == null
                ? TargetFrequency.DAILY : request.targetFrequency());
        habit.setStartDate(request.startDate() == null ? LocalDate.now() : request.startDate());
        habit.setStatus(request.status() == null ? HabitStatus.ACTIVE : request.status());
        habit.setCompleted(false);

        try {
            return habitDAO.create(habit);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create habit", e);
        }
    }

    public Habit update(long userId, long habitId, HabitRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        Habit habit = get(userId, habitId);

        if (request.name() != null) {
            habit.setName(ValidationUtil.required(request.name(), "Habit name", 100));
        }
        if (request.description() != null) {
            habit.setDescription(ValidationUtil.optional(request.description(), "Description", 2000));
        }
        if (request.category() != null) {
            habit.setCategory(ValidationUtil.optional(request.category(), "Category", 50));
        }
        if (request.habitType() != null) {
            habit.setHabitType(request.habitType());
        }
        if (request.targetValue() != null) {
            habit.setTargetValue(ValidationUtil.optionalPositive(request.targetValue(), "Target value"));
        }
        if (request.targetUnit() != null) {
            habit.setTargetUnit(ValidationUtil.optional(request.targetUnit(), "Target unit", 30));
        }
        if (request.targetFrequency() != null) {
            habit.setTargetFrequency(request.targetFrequency());
        }
        if (request.startDate() != null) {
            habit.setStartDate(request.startDate());
        }
        if (request.status() != null) {
            habit.setStatus(request.status());
        }

        try {
            if (!habitDAO.update(habit)) {
                throw new NotFoundException("Habit not found");
            }
            return get(userId, habitId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update habit", e);
        }
    }

    public Habit create(long userId, String name, String description) {
        return create(userId, new HabitRequest(name, description, null, null, null, null, null, null, null));
    }

    public Habit update(long userId, long habitId, String name, String description, Boolean completed) {
        Habit habit = get(userId, habitId);
        if (name != null) {
            habit.setName(ValidationUtil.required(name, "Habit name", 100));
        }
        if (description != null) {
            habit.setDescription(ValidationUtil.optional(description, "Description", 2000));
        }
        if (completed != null) {
            habit.setCompleted(completed);
        }
        try {
            if (!habitDAO.update(habit)) {
                throw new NotFoundException("Habit not found");
            }
            return get(userId, habitId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update habit", e);
        }
    }

    public void delete(long userId, long habitId) {
        try {
            if (!habitDAO.delete(habitId, userId)) {
                throw new NotFoundException("Habit not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete habit", e);
        }
    }
}
