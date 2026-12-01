package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;
import jakarta.json.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.example.entity.*;
import org.example.service.*;

import java.io.*;
import java.util.*;

@WebServlet("/internal/area-admin")
public class AreaAdminServlet extends HttpServlet {

    @Inject
    private AreaDraftService areaDraftService;

    @Inject
    private AreaVersionService areaVersionService;

    private AuthBean getAuthBean() {
        return CDI.current().select(AuthBean.class).get();
    }

    private boolean checkAdmin(HttpServletResponse response) throws IOException {
        AuthBean authBean = getAuthBean();

        if (!authBean.isAuthenticated()) {
            sendError(response, 401, "Необходимо войти в аккаунт");
            return false;
        }

        if (!authBean.isAdmin()) {
            sendError(response, 403, "Недостаточно прав");
            return false;
        }

        return true;
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        if (!Boolean.TRUE.equals(request.getAttribute("internalApiRequest"))) {
            sendError(response, 404, "Страница не найдена");
            return;
        }

        if (!checkAdmin(response)) {
            return;
        }

        try {
            AreaDraft draft = areaDraftService.getDraft();

            JsonObject json = Json.createObjectBuilder()
                    .add("offsetX", draft.getOffsetX())
                    .add("offsetY", draft.getOffsetY())
                    .add("rotationDegrees", draft.getRotationDegrees())
                    .add("version", draft.getLockVersion() == null
                            ? 0
                            : draft.getLockVersion())
                    .add("updatedAt", draft.getUpdatedAt().toString())
                    .build();

            sendJson(response, 200, json);

        } catch (Exception e) {
            sendError(response, 500, "Не удалось получить черновик");
        }
    }

    @Override
    protected void doPut(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        if (!Boolean.TRUE.equals(request.getAttribute("internalApiRequest"))) {
            sendError(response, 404, "Страница не найдена");
            return;
        }

        if (!checkAdmin(response)) {
            return;
        }

        try (JsonReader reader = Json.createReader(request.getInputStream())) {
            JsonObject json = reader.readObject();

            double offsetX = getNumber(json, "offsetX").doubleValue();
            double offsetY = getNumber(json, "offsetY").doubleValue();
            double rotationDegrees = getNumber(json, "rotationDegrees").doubleValue();
            long expectedVersion = getNumber(json, "version").longValue();

            AreaDraft draft = areaDraftService.updateDraft(
                    getAuthBean().getUserId(),
                    expectedVersion,
                    offsetX,
                    offsetY,
                    rotationDegrees
            );

            JsonObject result = Json.createObjectBuilder()
                    .add("message", "Черновик обновлён")
                    .add("offsetX", draft.getOffsetX())
                    .add("offsetY", draft.getOffsetY())
                    .add("rotationDegrees", draft.getRotationDegrees())
                    .add("version", draft.getLockVersion() == null
                            ? 0
                            : draft.getLockVersion())
                    .build();

            sendJson(response, 200, result);

        } catch (IllegalArgumentException e) {
            sendError(response, 400, e.getMessage());
        } catch (JsonException e) {
            sendError(response, 400, "Некорректный JSON");
        } catch (Exception e) {
            sendError(response, 500, "Не удалось обновить черновик");
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        if (!Boolean.TRUE.equals(request.getAttribute("internalApiRequest"))) {
            sendError(response, 404, "Страница не найдена");
            return;
        }

        if (!checkAdmin(response)) {
            return;
        }

        try {
            AreaVersion version = areaVersionService.publishDraft(
                    getAuthBean().getUserId()
            );

            JsonObject result = Json.createObjectBuilder()
                    .add("message", "Новая версия опубликована")
                    .add("versionNumber", version.getVersionNumber())
                    .add("offsetX", version.getOffsetX())
                    .add("offsetY", version.getOffsetY())
                    .add("rotationDegrees", version.getRotationDegrees())
                    .add("publishedAt", version.getPublishedAt().toString())
                    .build();

            sendJson(response, 200, result);

        } catch (IllegalArgumentException e) {
            sendError(response, 403, e.getMessage());
        } catch (Exception e) {
            sendError(response, 500, "Не удалось опубликовать версию");
        }
    }

    private JsonNumber getNumber(JsonObject json, String name) {
        if (!json.containsKey(name) || json.isNull(name)
                || json.get(name).getValueType() != JsonValue.ValueType.NUMBER) {
            throw new IllegalArgumentException(
                    "Поле " + name + " должно быть числом"
            );
        }

        return json.getJsonNumber(name);
    }

    private void sendJson(
            HttpServletResponse response,
            int status,
            JsonObject json
    ) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(json.toString());
    }

    private void sendError(
            HttpServletResponse response,
            int status,
            String message
    ) throws IOException {
        JsonObject json = Json.createObjectBuilder()
                .add("error", message)
                .build();

        sendJson(response, status, json);
    }
}