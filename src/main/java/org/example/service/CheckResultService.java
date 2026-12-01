package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.example.entity.AreaVersion;
import org.example.entity.CheckResult;
import org.example.entity.User;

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
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(r)) {
            throw new IllegalArgumentException("Координаты и радиус должны быть конечными числами");
        }

        if (r <= 0) {
            throw new IllegalArgumentException("Радиус должен быть положительным");
        }

        User user = entityManager.find(User.class, userId);
        if (user == null) {
            throw new IllegalArgumentException("Пользователь не найден");
        }

        AreaVersion areaVersion = entityManager.find(AreaVersion.class, areaVersionId);
        if (areaVersion == null) {
            throw new IllegalArgumentException("Версия области не найдена");
        }

        boolean hit = areaCheckService.checkHit(x, y, r);

        CheckResult result = new CheckResult(
                user,
                areaVersion,
                x,
                y,
                r,
                hit
        );

        entityManager.persist(result);

        return result;
    }
}
