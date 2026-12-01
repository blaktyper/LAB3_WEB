
package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.example.entity.AreaVersion;
import org.example.entity.CheckResult;
import org.example.entity.User;

import java.util.ArrayList;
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
                    point[0],
                    point[1],
                    point[2]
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
}
