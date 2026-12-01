
package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.example.entity.AreaVersion;

@ApplicationScoped
public class AreaVersionService {

    @PersistenceContext(unitName = "lab3PU")
    private EntityManager entityManager;

    @Transactional
    public AreaVersion getCurrentVersion() {
        AreaVersion currentVersion = entityManager.createQuery(
                        "SELECT a FROM AreaVersion a ORDER BY a.versionNumber DESC",
                        AreaVersion.class
                )
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .orElse(null);

        if (currentVersion != null) {
            return currentVersion;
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
}

