package com.lockin.service;

import com.lockin.dao.EnrollmentDAO;
import com.lockin.dao.ProgramDAO;
import com.lockin.dao.impl.EnrollmentDAOImpl;
import com.lockin.dao.impl.ProgramDAOImpl;
import com.lockin.exception.ConflictException;
import com.lockin.exception.DataAccessException;
import com.lockin.exception.ForbiddenException;
import com.lockin.exception.NotFoundException;
import com.lockin.exception.ValidationException;
import com.lockin.model.Enrollment;
import com.lockin.model.EnrollmentView;
import com.lockin.model.Program;
import com.lockin.model.ProgramRequest;
import com.lockin.model.ProgramTask;
import com.lockin.model.ProgramTaskRequest;
import com.lockin.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ProgramService {

    private final ProgramDAO programDAO;
    private final EnrollmentDAO enrollmentDAO;

    public ProgramService() {
        this(new ProgramDAOImpl(), new EnrollmentDAOImpl());
    }

    public ProgramService(ProgramDAO programDAO, EnrollmentDAO enrollmentDAO) {
        this.programDAO = programDAO;
        this.enrollmentDAO = enrollmentDAO;
    }

    public List<Program> list() {
        try {
            List<Program> programs = programDAO.findAll();
            for (Program program : programs) {
                program.setTasks(programDAO.findTasks(program.getId()));
            }
            return programs;
        } catch (SQLException e) {
            throw new DataAccessException("Could not list programs", e);
        }
    }

    public Program get(long programId) {
        try {
            Program program = programDAO.findById(programId)
                    .orElseThrow(() -> new NotFoundException("Program not found"));
            program.setTasks(programDAO.findTasks(programId));
            return program;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load program", e);
        }
    }

    public Program create(long userId, ProgramRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        Program program = new Program();
        program.setCreatorId(userId);
        program.setTitle(ValidationUtil.required(request.title(), "Program title", 150));
        program.setDescription(ValidationUtil.optional(request.description(), "Description", 5000));
        program.setDurationDays(ValidationUtil.requiredIntInRange(request.durationDays(),
                "Duration in days", 1, 365));

        List<ProgramTask> tasks = new ArrayList<>();
        if (request.tasks() != null) {
            for (ProgramTaskRequest taskRequest : request.tasks()) {
                tasks.add(validateTask(taskRequest, program.getDurationDays()));
            }
        }

        try {
            return programDAO.createWithTasks(program, tasks);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create program", e);
        }
    }

    public Program update(long userId, long programId, ProgramRequest request) {
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        Program program = get(programId);
        requireCreator(program, userId);

        if (request.title() != null) {
            program.setTitle(ValidationUtil.required(request.title(), "Program title", 150));
        }
        if (request.description() != null) {
            program.setDescription(ValidationUtil.optional(request.description(), "Description", 5000));
        }
        if (request.durationDays() != null) {
            int duration = ValidationUtil.requiredIntInRange(request.durationDays(),
                    "Duration in days", 1, 365);
            try {
                int maxDay = programDAO.maxTaskDay(programId);
                if (duration < maxDay) {
                    throw new ValidationException("Duration cannot be shorter than existing task days");
                }
            } catch (SQLException e) {
                throw new DataAccessException("Could not update program", e);
            }
            program.setDurationDays(duration);
        }

        try {
            if (!programDAO.update(program)) {
                throw new NotFoundException("Program not found");
            }
            return get(programId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update program", e);
        }
    }

    public void delete(long userId, long programId) {
        Program program = get(programId);
        requireCreator(program, userId);
        try {
            if (!programDAO.delete(programId, userId)) {
                throw new NotFoundException("Program not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete program", e);
        }
    }

    public ProgramTask addTask(long userId, long programId, ProgramTaskRequest request) {
        Program program = get(programId);
        requireCreator(program, userId);
        ProgramTask task = validateTask(request, program.getDurationDays());
        try {
            return programDAO.addTask(programId, task);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create program task", e);
        }
    }

    public ProgramTask updateTask(long userId, long programId, long taskId, ProgramTaskRequest request) {
        Program program = get(programId);
        requireCreator(program, userId);
        if (request == null) {
            throw new ValidationException("Request body is required");
        }
        ProgramTask task;
        try {
            task = programDAO.findTask(programId, taskId)
                    .orElseThrow(() -> new NotFoundException("Program task not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not update program task", e);
        }

        if (request.title() != null) {
            task.setTitle(ValidationUtil.required(request.title(), "Task title", 150));
        }
        if (request.description() != null) {
            task.setDescription(ValidationUtil.optional(request.description(), "Description", 2000));
        }
        if (request.dayNumber() != null) {
            task.setDayNumber(ValidationUtil.requiredIntInRange(request.dayNumber(),
                    "Day number", 1, program.getDurationDays()));
        }

        try {
            if (!programDAO.updateTask(programId, taskId, task)) {
                throw new NotFoundException("Program task not found");
            }
            return programDAO.findTask(programId, taskId)
                    .orElseThrow(() -> new NotFoundException("Program task not found"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not update program task", e);
        }
    }

    public void deleteTask(long userId, long programId, long taskId) {
        Program program = get(programId);
        requireCreator(program, userId);
        try {
            if (!programDAO.deleteTask(programId, taskId)) {
                throw new NotFoundException("Program task not found");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete program task", e);
        }
    }

    public EnrollmentView enroll(long userId, long programId) {
        Program program = get(programId);
        try {
            if (enrollmentDAO.findByUserAndProgram(userId, programId).isPresent()) {
                throw new ConflictException("You are already enrolled in this program");
            }
            Enrollment enrollment = enrollmentDAO.create(userId, programId, LocalDate.now());
            return toView(enrollment, program);
        } catch (SQLException e) {
            throw new DataAccessException("Could not enroll in program", e);
        }
    }

    public List<EnrollmentView> listEnrollments(long userId) {
        try {
            List<EnrollmentView> views = new ArrayList<>();
            for (Enrollment enrollment : enrollmentDAO.findByUserId(userId)) {
                Program program = programDAO.findById(enrollment.getProgramId())
                        .orElseThrow(() -> new NotFoundException("Program not found"));
                views.add(toView(enrollment, program));
            }
            return views;
        } catch (SQLException e) {
            throw new DataAccessException("Could not list enrollments", e);
        }
    }

    public EnrollmentView getEnrollment(long userId, long enrollmentId) {
        try {
            Enrollment enrollment = enrollmentDAO.findByIdAndUserId(enrollmentId, userId)
                    .orElseThrow(() -> new NotFoundException("Enrollment not found"));
            Program program = programDAO.findById(enrollment.getProgramId())
                    .orElseThrow(() -> new NotFoundException("Program not found"));
            return toView(enrollment, program);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load enrollment", e);
        }
    }

    public EnrollmentView completeTask(long userId, long enrollmentId, long taskId) {
        try {
            if (!enrollmentDAO.completeTask(enrollmentId, userId, taskId)) {
                throw new NotFoundException("Enrollment or task not found");
            }
            Enrollment enrollment = enrollmentDAO.findByIdAndUserId(enrollmentId, userId)
                    .orElseThrow(() -> new NotFoundException("Enrollment not found"));
            Program program = programDAO.findById(enrollment.getProgramId())
                    .orElseThrow(() -> new NotFoundException("Program not found"));
            return toView(enrollment, program);
        } catch (SQLException e) {
            throw new DataAccessException("Could not complete program task", e);
        }
    }

    private EnrollmentView toView(Enrollment enrollment, Program program) throws SQLException {
        int totalTasks = enrollmentDAO.countTasks(program.getId());
        int completedTasks = enrollmentDAO.countCompletedTasks(enrollment.getId());
        double progress = totalTasks == 0 ? 100.0
                : Math.round(completedTasks * 10000.0 / totalTasks) / 100.0;
        return new EnrollmentView(enrollment.getId(), program.getId(), program.getTitle(),
                enrollment.getStartDate(), enrollment.getEndDate(), enrollment.getStatus(),
                totalTasks, completedTasks, progress,
                enrollmentDAO.findCompletedTaskIds(enrollment.getId()), enrollment.getCreatedAt());
    }

    private static void requireCreator(Program program, long userId) {
        if (program.getCreatorId() != userId) {
            throw new ForbiddenException("Only the program creator can modify this program");
        }
    }

    private static ProgramTask validateTask(ProgramTaskRequest request, int durationDays) {
        if (request == null) {
            throw new ValidationException("Task data is required");
        }
        ProgramTask task = new ProgramTask();
        task.setTitle(ValidationUtil.required(request.title(), "Task title", 150));
        task.setDescription(ValidationUtil.optional(request.description(), "Description", 2000));
        task.setDayNumber(ValidationUtil.requiredIntInRange(request.dayNumber(),
                "Day number", 1, durationDays));
        return task;
    }
}
