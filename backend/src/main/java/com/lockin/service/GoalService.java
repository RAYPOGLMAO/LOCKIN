package com.lockin.service;

import com.lockin.dao.GoalDAO;
import com.lockin.dao.HabitDAO;
import com.lockin.dao.impl.GoalDAOImpl;
import com.lockin.dao.impl.HabitDAOImpl;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.Goal;
import com.lockin.model.GoalRequest;
import com.lockin.model.enums.GoalStatus;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class GoalService {

    private final GoalDAO goalDAO;
    private final HabitDAO habitDAO;

    public GoalService() {
        this(new GoalDAOImpl(), new HabitDAOImpl());
    }

    public GoalService(GoalDAO goalDAO, HabitDAO habitDAO) {
        this.goalDAO = goalDAO;
        this.habitDAO = habitDAO;
    }

    public List<Goal> list(long userId) {
        try {
            return goalDAO.findByUserId(userId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not list goals", e);
        }
    }

    public Goal get(long userId, long goalId) {
        try {
            return goalDAO.findByIdAndUserId(goalId, userId)
                    .orElseThrow(() -> new NotFoundException("Goal not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not load goal", e);
        }
    }

    public Goal create(long userId, GoalRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        Goal goal = new Goal();
        goal.setUserId(userId);
        goal.setTitle(ValidationUtil.required(request.title(), "Goal title", 150));
        goal.setDescription(ValidationUtil.optional(request.description(), "Description", 2000));
        goal.setHabitId(validateHabit(userId, request.habitId()));
        goal.setDeadline(request.deadline());
        goal.setStatus(request.status() == null ? GoalStatus.ACTIVE : request.status());
        Integer progress = ValidationUtil.optionalIntInRange(request.progressPercent(),
                "Progress percent", 0, 100);
        goal.setProgressPercent(progress == null ? 0 : progress);

        try {
            return goalDAO.create(goal);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create goal", e);
        }
    }

    public Goal update(long userId, long goalId, GoalRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        Goal goal = get(userId, goalId);

        if (request.title() != null) {
            goal.setTitle(ValidationUtil.required(request.title(), "Goal title", 150));
        }
        if (request.description() != null) {
            goal.setDescription(ValidationUtil.optional(request.description(), "Description", 2000));
        }
        if (request.habitId() != null) {
            goal.setHabitId(validateHabit(userId, request.habitId()));
        }
        if (request.deadline() != null) {
            goal.setDeadline(request.deadline());
        }
        if (request.status() != null) {
            goal.setStatus(request.status());
        }
        if (request.progressPercent() != null) {
            goal.setProgressPercent(ValidationUtil.optionalIntInRange(request.progressPercent(),
                    "Progress percent", 0, 100));
        }

        try {
            if (!goalDAO.update(goal)) {
                throw new NotFoundException("Goal not found");
            }
            return get(userId, goalId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update goal", e);
        }
    }

    public void delete(long userId, long goalId) {
        try {
            if (!goalDAO.delete(goalId, userId)) {
                throw new NotFoundException("Goal not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete goal", e);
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
