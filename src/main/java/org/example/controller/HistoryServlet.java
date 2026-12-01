
package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;
import jakarta.json.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.example.entity.CheckResult;
import org.example.service.HistoryService;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@WebServlet("/internal/history")
public class HistoryServlet extends HttpServlet {

    @Inject
    private HistoryService historyService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        if (!Boolean.TRUE.equals(request.getAttribute("internalApiRequest"))) {
            response.sendError(404);
            return;
        }

        AuthBean authBean = CDI.current().select(AuthBean.class).get();

        if (!authBean.isAuthenticated()) {
            response.sendError(401);
            return;
        }

        try {
            int page = Integer.parseInt(request.getParameter("page") == null
                    ? "0" : request.getParameter("page"));

            int size = Integer.parseInt(request.getParameter("size") == null
                    ? "10" : request.getParameter("size"));

            if (page < 0 || page > 100000 || size < 1 || size > 100) {
                throw new IllegalArgumentException();
            }

            String versionValue = request.getParameter("version");
            Integer version = versionValue == null || versionValue.isBlank()
                    ? null : Integer.parseInt(versionValue);

            String hitValue = request.getParameter("hit");
            Boolean hit = hitValue == null || hitValue.isBlank() || hitValue.equals("all")
                    ? null : Boolean.parseBoolean(hitValue);

            if (hitValue != null && !hitValue.isBlank()
                    && !hitValue.equals("all")
                    && !hitValue.equals("true")
                    && !hitValue.equals("false")) {
                throw new IllegalArgumentException();
            }

            String fromValue = request.getParameter("from");
            String toValue = request.getParameter("to");

            Instant from = fromValue == null || fromValue.isBlank()
                    ? null : Instant.parse(fromValue);

            Instant to = toValue == null || toValue.isBlank()
                    ? null : Instant.parse(toValue);

            if (from != null && to != null && from.isAfter(to)) {
                throw new IllegalArgumentException();
            }

            List<CheckResult> results = historyService.findPage(
                    authBean.getUserId(),
                    page,
                    size,
                    version,
                    hit,
                    from,
                    to,
                    request.getParameter("sort"),
                    request.getParameter("direction")
            );

            long total = historyService.count(
                    authBean.getUserId(), version, hit, from, to
            );

            JsonArrayBuilder items = Json.createArrayBuilder();

            for (CheckResult result : results) {
                items.add(Json.createObjectBuilder()
                        .add("id", result.getId())
                        .add("x", result.getX())
                        .add("y", result.getY())
                        .add("r", result.getR())
                        .add("hit", result.isHit())
                        .add("createdAt", result.getCreatedAt().toString())
                        .add("version", result.getAreaVersion().getVersionNumber()));
            }

            JsonObject json = Json.createObjectBuilder()
                    .add("results", items)
                    .add("page", page)
                    .add("size", size)
                    .add("total", total)
                    .add("totalPages", (total + size - 1) / size)
                    .build();

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

            try (JsonWriter writer = Json.createWriter(response.getWriter())) {
                writer.writeObject(json);
            }
        } catch (IllegalArgumentException | java.time.DateTimeException e) {
            response.sendError(400, "Некорректные параметры истории");
        }
    }
}
