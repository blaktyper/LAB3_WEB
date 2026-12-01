
package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.example.entity.AreaVersion;
import org.example.entity.CheckResult;
import org.example.entity.IdempotencyRecord;
import org.example.entity.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

@ApplicationScoped
public class CheckResultService {

    @PersistenceContext(unitName = "lab3PU")
    private EntityManager entityManager;

    @Inject
    private AreaCheckService areaCheckService;

    @Transactional
    public CheckResult checkAndSave(
            Long userId,
            Long areaVersionId,
            double x,
            double y,
            double r
    ) {
        List<double[]> points = new ArrayList<>();
        points.add(new double[]{x, y, r});

        return checkAndSaveBatch(userId, areaVersionId, points).get(0);
    }

    @Transactional
    public List<CheckResult> checkAndSaveBatch(
            Long userId,
            Long areaVersionId,
            List<double[]> points
    ) {
        if (userId == null || areaVersionId == null) {
            throw new IllegalArgumentException("Не указан пользователь или версия области");
        }

        if (points == null || points.isEmpty()) {
            throw new IllegalArgumentException("Список точек пуст");
        }

        if (points.size() > 500) {
            throw new IllegalArgumentException("Нельзя отправить больше 500 точек");
        }

        User user = entityManager.find(User.class, userId);

        if (user == null) {
            throw new IllegalArgumentException("Пользователь не найден");
        }

        AreaVersion areaVersion = entityManager.find(
                AreaVersion.class,
                areaVersionId
        );

        if (areaVersion == null) {
            throw new IllegalArgumentException("Версия области не найдена");
        }

        for (double[] point : points) {
            if (point == null || point.length != 3) {
                throw new IllegalArgumentException("Некорректная точка");
            }

            double x = point[0];
            double y = point[1];
            double r = point[2];

            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(r)) {
                throw new IllegalArgumentException("Координаты должны быть конечными числами");
            }

            if (r <= 0) {
                throw new IllegalArgumentException("Радиус должен быть положительным");
            }
        }

        List<CheckResult> results = new ArrayList<>();

        for (double[] point : points) {
            boolean hit = areaCheckService.checkHit(
                    point[0], point[1], point[2], areaVersion
            );

            CheckResult result = new CheckResult(
                    user,
                    areaVersion,
                    point[0],
                    point[1],
                    point[2],
                    hit
            );

            entityManager.persist(result);
            results.add(result);
        }

        entityManager.flush();

        return results;
    }

    @Transactional
    public String checkAndSaveIdempotent(
            Long userId,
            Long areaVersionId,
            Integer versionNumber,
            String key,
            List<double[]> points
    ) {
        if (key == null || key.isBlank() || key.length() > 100) {
            throw new IllegalArgumentException("Некорректный Idempotency-Key");
        }

        String hash = createHash(points);

        entityManager.createNativeQuery(
                        "INSERT INTO idempotency_records " +
                                "(user_id, idempotency_key, content_hash, response_json) " +
                                "VALUES (?, ?, ?, '') " +
                                "ON CONFLICT (user_id, idempotency_key) DO NOTHING"
                )
                .setParameter(1, userId)
                .setParameter(2, key)
                .setParameter(3, hash)
                .executeUpdate();

        List<IdempotencyRecord> records = entityManager.createQuery(
                        "SELECT i FROM IdempotencyRecord i " +
                                "WHERE i.user.id = :userId AND i.idempotencyKey = :key",
                        IdempotencyRecord.class
                )
                .setParameter("userId", userId)
                .setParameter("key", key)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();

        if (records.isEmpty()) {
            throw new IllegalStateException("Не удалось обработать запрос");
        }

        IdempotencyRecord record = records.get(0);

        if (!record.getContentHash().equals(hash)) {
            throw new IllegalStateException(
                    "Idempotency-Key уже использован с другими данными"
            );
        }

        if (!record.getResponseJson().isEmpty()) {
            return record.getResponseJson();
        }

        List<CheckResult> results = checkAndSaveBatch(
                userId,
                areaVersionId,
                points
        );

        var array = Json.createArrayBuilder();

        for (CheckResult result : results) {
            array.add(Json.createObjectBuilder()
                    .add("id", result.getId())
                    .add("x", result.getX())
                    .add("y", result.getY())
                    .add("r", result.getR())
                    .add("hit", result.isHit())
                    .add("createdAt", result.getCreatedAt().toString()));
        }

        String response = Json.createObjectBuilder()
                .add("areaVersion", versionNumber)
                .add("results", array)
                .build()
                .toString();

        record.setResponseJson(response);
        entityManager.flush();

        return response;
    }

    private String createHash(List<double[]> points) {
        if (points == null || points.isEmpty()) {
            throw new IllegalArgumentException("Список точек пуст");
        }

        StringBuilder content = new StringBuilder();

        for (double[] point : points) {
            if (point == null || point.length != 3) {
                throw new IllegalArgumentException("Некорректная точка");
            }

            content.append(Double.toHexString(point[0])).append('|')
                    .append(Double.toHexString(point[1])).append('|')
                    .append(Double.toHexString(point[2])).append(';');
        }

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(content.toString().getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
