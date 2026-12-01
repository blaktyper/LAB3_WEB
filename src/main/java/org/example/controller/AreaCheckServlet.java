
package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.entity.AreaVersion;
import org.example.entity.CheckResult;
import org.example.service.AreaVersionService;
import org.example.service.CheckResultService;

import jakarta.inject.Inject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/internal/area-check")
public class AreaCheckServlet extends HttpServlet {

    @Inject
    private CheckResultService checkResultService;

    @Inject
    private AreaVersionService areaVersionService;

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        if (!Boolean.TRUE.equals(request.getAttribute("internalApiRequest"))) {
            sendError(response, 404, "Страница не найдена");
            return;
        }

        AuthBean authBean = CDI.current()
                .select(AuthBean.class)
                .get();

        if (!authBean.isAuthenticated()) {
            sendError(response, 401, "Необходимо войти в аккаунт");
            return;
        }

        if (request.getContentLengthLong() > 1_000_000) {
            sendError(response, 413, "Слишком большой запрос");
            return;
        }

        try (JsonReader reader = Json.createReader(request.getInputStream())) {
            JsonObject json = reader.readObject();

            List<double[]> points = readPoints(json);

            AreaVersion areaVersion = areaVersionService.getCurrentVersion();

            List<CheckResult> results = checkResultService.checkAndSaveBatch(
                    authBean.getUserId(),
                    areaVersion.getId(),
                    points
            );

            sendResults(response, results, areaVersion.getVersionNumber());

        } catch (IllegalArgumentException e) {
            sendError(response, 400, e.getMessage());
        } catch (jakarta.json.JsonException e) {
            sendError(response, 400, "Некорректный JSON");
        } catch (Exception e) {
            sendError(response, 500, "Не удалось обработать запрос");
        }
    }

    private List<double[]> readPoints(JsonObject json) {
        List<double[]> points = new ArrayList<>();

        if (json.containsKey("points")) {
            JsonArray array = json.getJsonArray("points");

            if (array.isEmpty()) {
                throw new IllegalArgumentException("Список точек пуст");
            }

            if (array.size() > 500) {
                throw new IllegalArgumentException("Нельзя отправить больше 500 точек");
            }

            for (int i = 0; i < array.size(); i++) {
                if (!array.get(i).getValueType().equals(
                        jakarta.json.JsonValue.ValueType.OBJECT
                )) {
                    throw new IllegalArgumentException("Некорректный формат точки");
                }

                JsonObject point = array.getJsonObject(i);

                points.add(new double[]{
                        getNumber(point, "x"),
                        getNumber(point, "y"),
                        getNumber(point, "r")
                });
            }
        } else {
            points.add(new double[]{
                    getNumber(json, "x"),
                    getNumber(json, "y"),
                    getNumber(json, "r")
            });
        }

        return points;
    }

    private double getNumber(JsonObject json, String name) {
        if (!json.containsKey(name) || json.isNull(name)) {
            throw new IllegalArgumentException("Отсутствует поле " + name);
        }

        try {
            return json.getJsonNumber(name).doubleValue();
        } catch (ClassCastException e) {
            throw new IllegalArgumentException("Поле " + name + " должно быть числом");
        }
    }

    private void sendResults(
            HttpServletResponse response,
            List<CheckResult> results,
            Integer versionNumber
    ) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        var builder = Json.createObjectBuilder();
        var arrayBuilder = Json.createArrayBuilder();

        for (CheckResult result : results) {
            arrayBuilder.add(
                    Json.createObjectBuilder()
                            .add("id", result.getId())
                            .add("x", result.getX())
                            .add("y", result.getY())
                            .add("r", result.getR())
                            .add("hit", result.isHit())
                            .add("createdAt", result.getCreatedAt().toString())
            );
        }

        builder.add("areaVersion", versionNumber);
        builder.add("results", arrayBuilder);

        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write(builder.build().toString());
    }

    private void sendError(
            HttpServletResponse response,
            int status,
            String message
    ) throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String json = Json.createObjectBuilder()
                .add("error", message)
                .build()
                .toString();

        response.getWriter().write(json);
    }
}
