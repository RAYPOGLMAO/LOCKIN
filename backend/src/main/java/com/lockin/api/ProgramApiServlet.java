package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.EnrollmentView;
import com.lockin.model.Program;
import com.lockin.model.ProgramRequest;
import com.lockin.model.ProgramTask;
import com.lockin.model.ProgramTaskRequest;
import com.lockin.service.ProgramService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

public class ProgramApiServlet extends BaseApiServlet {

    private final ProgramService programService = new ProgramService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String[] parts = pathParts(request);
        if (parts.length == 0) {
            List<Program> programs = programService.list();
            send(response, 200, ApiResponse.ok(programs));
        } else if (parts.length == 1) {
            send(response, 200, ApiResponse.ok(programService.get(parseId(parts[0]))));
        } else if (parts.length == 2 && "tasks".equals(parts[1])) {
            send(response, 200, ApiResponse.ok(programService.get(parseId(parts[0])).getTasks()));
        } else {
            sendError(response, 404, "Unknown endpoint");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 0) {
            ProgramRequest body = parseBody(request, ProgramRequest.class);
            send(response, 201, ApiResponse.ok("Program created", programService.create(userId, body)));
            return;
        }
        if (parts.length == 2) {
            long programId = parseId(parts[0]);
            if ("enroll".equals(parts[1])) {
                EnrollmentView enrollment = programService.enroll(userId, programId);
                send(response, 201, ApiResponse.ok("Enrolled in program", enrollment));
                return;
            }
            if ("tasks".equals(parts[1])) {
                ProgramTaskRequest body = parseBody(request, ProgramTaskRequest.class);
                ProgramTask task = programService.addTask(userId, programId, body);
                send(response, 201, ApiResponse.ok("Program task created", task));
                return;
            }
        }
        sendError(response, 404, "Unknown endpoint");
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 1) {
            ProgramRequest body = parseBody(request, ProgramRequest.class);
            send(response, 200, ApiResponse.ok("Program updated",
                    programService.update(userId, parseId(parts[0]), body)));
            return;
        }
        if (parts.length == 3 && "tasks".equals(parts[1])) {
            ProgramTaskRequest body = parseBody(request, ProgramTaskRequest.class);
            ProgramTask task = programService.updateTask(userId, parseId(parts[0]), parseId(parts[2]), body);
            send(response, 200, ApiResponse.ok("Program task updated", task));
            return;
        }
        sendError(response, 404, "Unknown endpoint");
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 1) {
            programService.delete(userId, parseId(parts[0]));
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        if (parts.length == 3 && "tasks".equals(parts[1])) {
            programService.deleteTask(userId, parseId(parts[0]), parseId(parts[2]));
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        sendError(response, 404, "Unknown endpoint");
    }
}
