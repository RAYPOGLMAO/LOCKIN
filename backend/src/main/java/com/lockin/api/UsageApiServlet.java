package com.lockin.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.lockin.model.ApiResponse;
import com.lockin.model.PageResult;
import com.lockin.model.UsageRecord;
import com.lockin.model.UsageRequest;
import com.lockin.model.UsageStatistics;
import com.lockin.service.UsageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class UsageApiServlet extends BaseApiServlet {

    private final UsageService usageService = new UsageService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = currentUserId(request);
        String[] parts = pathParts(request);

        if (parts.length == 0) {
            PageResult<UsageRecord> page = usageService.list(userId,
                    dateParam(request, "from", null),
                    dateParam(request, "to", null),
                    request.getParameter("application"),
                    pageParam(request),
                    sizeParam(request));
            send(response, 200, ApiResponse.ok(page));
            return;
        }
        if (parts.length == 1 && "statistics".equals(parts[0])) {
            UsageStatistics statistics = usageService.statistics(userId,
                    dateParam(request, "from", null),
                    dateParam(request, "to", null),
                    request.getParameter("period"));
            send(response, 200, ApiResponse.ok(statistics));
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

        JsonNode body = parseBodyTree(request);
        List<UsageRequest> records = new ArrayList<>();
        if (body.isArray()) {
            for (JsonNode node : body) {
                records.add(convert(node, UsageRequest.class));
            }
        } else {
            records.add(convert(body, UsageRequest.class));
        }

        usageService.record(userId, records);
        send(response, 201, ApiResponse.ok("Usage recorded", null));
    }
}
