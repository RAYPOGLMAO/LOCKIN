package com.lockin.api;

import com.lockin.model.ApiResponse;
import com.lockin.model.JournalEntry;
import com.lockin.model.JournalRequest;
import com.lockin.model.PageResult;
import com.lockin.service.JournalService;
import com.lockin.util.ValidationUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class JournalApiServlet extends BaseApiServlet {

    private final JournalService journalService = new JournalService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 0) {
            String habitParam = ValidationUtil.trimToNull(request.getParameter("habitId"));
            Long habitId = habitParam == null ? null : parseId(habitParam);
            PageResult<JournalEntry> page = journalService.list(userId, habitId,
                    dateParam(request, "from", null),
                    dateParam(request, "to", null),
                    pageParam(request),
                    sizeParam(request));
            send(response, 200, ApiResponse.ok(page));
            return;
        }
        if (parts.length == 1) {
            send(response, 200, ApiResponse.ok(journalService.get(userId, parseId(parts[0]))));
            return;
        }
        sendError(response, 404, "Unknown endpoint");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        if (pathParts(request).length != 0) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        JournalRequest body = parseBody(request, JournalRequest.class);
        send(response, 201, ApiResponse.ok("Journal entry created", journalService.create(userId, body)));
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        JournalRequest body = parseBody(request, JournalRequest.class);
        send(response, 200, ApiResponse.ok("Journal entry updated",
                journalService.update(userId, parseId(parts[0]), body)));
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);
        if (parts.length != 1) {
            sendError(response, 404, "Unknown endpoint");
            return;
        }
        journalService.delete(userId, parseId(parts[0]));
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
