package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.example.entity.AreaDraft;
import org.example.entity.AreaVersion;
import org.example.entity.User;
import org.example.entity.UserRole;

import java.util.List;

@ApplicationScoped
public class AreaVersionService {

    @PersistenceContext(unitName = "lab3PU")
    private EntityManager entityManager;

    @Inject
    private AreaDraftService areaDraftService;

    @Transactional
    public AreaVersion getCurrentVersion() {
        List<AreaVersion> versions = entityManager.createQuery(
                        "SELECT a FROM AreaVersion a ORDER BY a.versionNumber DESC",
                        AreaVersion.class
                )
                .setMaxResults(1)
                .getResultList();

        if (!versions.isEmpty()) {
            return versions.get(0);
        }

        AreaVersion initialVersion = new AreaVersion(
                1,
                0,
                0,
                0,
                null
        );

        entityManager.persist(initialVersion);
        entityManager.flush();

        return initialVersion;
    }

    @Transactional
    public AreaVersion publishDraft(Long userId) {
        User user = entityManager.find(User.class, userId);

        if (user == null || user.getRole() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Недостаточно прав для публикации");
        }

        AreaDraft draft = areaDraftService.getDraft();

        List<Integer> versions = entityManager.createQuery(
                        "SELECT MAX(a.versionNumber) FROM AreaVersion a",
                        Integer.class
                )
                .getResultList();

        Integer currentNumber = versions.get(0);

        if (currentNumber == null) {
            currentNumber = 0;
        }

        AreaVersion newVersion = new AreaVersion(
                currentNumber + 1,
                draft.getOffsetX(),
                draft.getOffsetY(),
                draft.getRotationDegrees(),
                user
        );

        entityManager.persist(newVersion);
        entityManager.flush();

        return newVersion;
    }
}