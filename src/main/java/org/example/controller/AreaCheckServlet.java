
package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;
import jakarta.json.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.example.entity.AreaVersion;
import org.example.service.AreaVersionService;
import org.example.service.CheckResultService;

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
    ) throws IOException {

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

        String key = request.getHeader("Idempotency-Key");

        if (key == null || key.isBlank() || key.length() > 100) {
            sendError(response, 400, "Необходимо передать Idempotency-Key");
            return;
        }

        List<double[]> points;

        try (JsonReader reader = Json.createReader(request.getInputStream())) {
            points = readPoints(reader.readObject());

        } catch (JsonException e) {
            sendError(response, 400, "Некорректный JSON");
            return;

        } catch (IllegalArgumentException e) {
            sendError(response, 400, e.getMessage());
            return;
        }

        try {
            AreaVersion areaVersion = areaVersionService.getCurrentVersion();

            String result = checkResultService.checkAndSaveIdempotent(
                    authBean.getUserId(),
                    areaVersion.getId(),
                    areaVersion.getVersionNumber(),
                    key,
                    points
            );

            response.setStatus(200);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(result);

        } catch (IllegalStateException e) {
            sendError(response, 409, e.getMessage());

        } catch (IllegalArgumentException e) {
            sendError(response, 400, e.getMessage());

        } catch (Exception e) {
            sendError(response, 500, "Не удалось обработать запрос");
        }
    }

    private List<double[]> readPoints(JsonObject json) {
        List<double[]> points = new ArrayList<>();

        if (json.containsKey("points")) {
            if (json.get("points").getValueType() != JsonValue.ValueType.ARRAY) {
                throw new IllegalArgumentException("Поле points должно быть массивом");
            }

            JsonArray array = json.getJsonArray("points");

            if (array.isEmpty()) {
                throw new IllegalArgumentException("Список точек пуст");
            }

            if (array.size() > 500) {
                throw new IllegalArgumentException("Нельзя отправить больше 500 точек");
            }

            for (int i = 0; i < array.size(); i++) {
                if (array.get(i).getValueType() != JsonValue.ValueType.OBJECT) {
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

    private void sendError(
            HttpServletResponse response,
            int status,
            String message
    ) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                Json.createObjectBuilder()
                        .add("error", message)
                        .build()
                        .toString()
        );
    }
}
