
package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.example.entity.AreaDraft;
import org.example.entity.User;
import org.example.entity.UserRole;

@ApplicationScoped
public class AreaDraftService {

    @PersistenceContext(unitName = "lab3PU")
    private EntityManager entityManager;

    @Transactional
    public AreaDraft getDraft() {
        AreaDraft draft = entityManager.find(AreaDraft.class, 1L);

        if (draft == null) {
            draft = new AreaDraft(1L);
            entityManager.persist(draft);
            entityManager.flush();
        }

        return draft;
    }

    @Transactional
    public AreaDraft updateDraft(
            Long userId,
            Long expectedVersion,
            double offsetX,
            double offsetY,
            double rotationDegrees
    ) {
        if (!Double.isFinite(offsetX)
                || !Double.isFinite(offsetY)
                || !Double.isFinite(rotationDegrees)) {
            throw new IllegalArgumentException("Параметры должны быть конечными числами");
        }

        User user = entityManager.find(User.class, userId);

        if (user == null || user.getRole() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Недостаточно прав");
        }

        AreaDraft draft = getDraft();

        if (expectedVersion == null
                || !expectedVersion.equals(draft.getLockVersion())) {
            throw new OptimisticLockException(
                    "Черновик уже был изменён. Загрузите его заново"
            );
        }

        draft.update(offsetX, offsetY, rotationDegrees, user);

        entityManager.flush();

        return draft;
    }
}
