package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.EnrollmentView;
import com.lockin.service.ProgramService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

public class EnrollmentApiServlet extends BaseApiServlet {

    private final ProgramService programService = new ProgramService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length == 0) {
            List<EnrollmentView> enrollments = programService.listEnrollments(userId);
            send(response, 200, ApiResponse.ok(enrollments));
        } else if (parts.length == 1) {
            send(response, 200, ApiResponse.ok(programService.getEnrollment(userId, parseId(parts[0]))));
        } else {
            sendError(response, 404, "Unknown endpoint");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length == 4 && "tasks".equals(parts[1]) && "complete".equals(parts[3])) {
            EnrollmentView enrollment = programService.completeTask(userId, parseId(parts[0]),
                    parseId(parts[2]));
            send(response, 200, ApiResponse.ok("Task completed", enrollment));
            return;
        }
        sendError(response, 404, "Unknown endpoint");
    }
}
