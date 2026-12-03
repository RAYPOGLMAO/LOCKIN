package com.lockin.service;

import com.lockin.dao.EnrollmentDAO;
import com.lockin.dao.ProgramDAO;
import com.lockin.exception.ConflictException;
import com.lockin.exception.ForbiddenException;
import com.lockin.exception.ValidationException;
import com.lockin.model.Enrollment;
import com.lockin.model.Program;
import com.lockin.model.ProgramRequest;
import com.lockin.model.ProgramTask;
import com.lockin.model.ProgramTaskRequest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProgramServiceTest {

    @Test
    void createStoresTasks() throws Exception {
        ProgramDAO programDAO = mock(ProgramDAO.class);
        EnrollmentDAO enrollmentDAO = mock(EnrollmentDAO.class);
        when(programDAO.createWithTasks(any(Program.class), anyList())).thenAnswer(invocation -> {
            Program program = invocation.getArgument(0);
            program.setId(3L);
            program.setTasks(invocation.getArgument(1));
            return program;
        });

        ProgramService service = new ProgramService(programDAO, enrollmentDAO);
        Program program = service.create(7L, new ProgramRequest("30 day focus", null, 30,
                List.of(new ProgramTaskRequest("Day 1", null, 1))));

        assertEquals(3L, program.getId());
        assertEquals(7L, program.getCreatorId());
        assertEquals(1, program.getTasks().size());
    }

    @Test
    void createRejectsTaskOutsideProgramDuration() throws Exception {
        ProgramService service = new ProgramService(mock(ProgramDAO.class), mock(EnrollmentDAO.class));

        assertThrows(ValidationException.class, () -> service.create(7L,
                new ProgramRequest("Short", null, 3,
                        List.of(new ProgramTaskRequest("Too late", null, 4)))));
    }

    @Test
    void onlyCreatorCanUpdateProgram() throws Exception {
        ProgramDAO programDAO = mock(ProgramDAO.class);
        Program program = new Program();
        program.setId(3L);
        program.setCreatorId(2L);
        program.setTitle("Original");
        program.setDurationDays(10);
        when(programDAO.findById(3L)).thenReturn(Optional.of(program));
        when(programDAO.findTasks(3L)).thenReturn(List.of());

        ProgramService service = new ProgramService(programDAO, mock(EnrollmentDAO.class));

        assertThrows(ForbiddenException.class, () -> service.update(1L, 3L,
                new ProgramRequest("Hijacked", null, 10, null)));
    }

    @Test
    void duplicateEnrollmentIsRejected() throws Exception {
        ProgramDAO programDAO = mock(ProgramDAO.class);
        EnrollmentDAO enrollmentDAO = mock(EnrollmentDAO.class);
        Program program = new Program();
        program.setId(3L);
        program.setCreatorId(2L);
        program.setDurationDays(10);
        when(programDAO.findById(3L)).thenReturn(Optional.of(program));
        when(programDAO.findTasks(3L)).thenReturn(List.of());
        when(enrollmentDAO.findByUserAndProgram(1L, 3L)).thenReturn(Optional.of(new Enrollment()));

        ProgramService service = new ProgramService(programDAO, enrollmentDAO);

        assertThrows(ConflictException.class, () -> service.enroll(1L, 3L));
    }
}
