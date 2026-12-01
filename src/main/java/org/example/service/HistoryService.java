
package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import org.example.entity.CheckResult;

import java.io.PrintWriter;
import java.time.Instant;
import java.util.List;

@ApplicationScoped
public class HistoryService {

    @PersistenceContext(unitName = "lab3PU")
    private EntityManager entityManager;

    @Transactional
    public List<CheckResult> findPage(
            Long userId,
            int page,
            int size,
            Integer version,
            Boolean hit,
            Instant from,
            Instant to,
            String sort,
            String direction) {

        StringBuilder jpql = new StringBuilder(
                "SELECT c FROM CheckResult c JOIN FETCH c.areaVersion WHERE c.user.id = :userId"
        );

        if (version != null) {
            jpql.append(" AND c.areaVersion.versionNumber = :version");
        }
        if (hit != null) {
            jpql.append(" AND c.hit = :hit");
        }
        if (from != null) {
            jpql.append(" AND c.createdAt >= :from");
        }
        if (to != null) {
            jpql.append(" AND c.createdAt <= :to");
        }

        String sortField = switch (sort == null ? "" : sort) {
            case "id" -> "c.id";
            case "x" -> "c.x";
            case "y" -> "c.y";
            case "r" -> "c.r";
            case "hit" -> "c.hit";
            case "version" -> "c.areaVersion.versionNumber";
            default -> "c.createdAt";
        };

        String order = "asc".equalsIgnoreCase(direction) ? "ASC" : "DESC";
        jpql.append(" ORDER BY ").append(sortField).append(" ").append(order);

        if (!"id".equals(sort)) {
            jpql.append(", c.id DESC");
        }

        TypedQuery<CheckResult> query = entityManager.createQuery(
                jpql.toString(), CheckResult.class
        );

        query.setParameter("userId", userId);

        if (version != null) query.setParameter("version", version);
        if (hit != null) query.setParameter("hit", hit);
        if (from != null) query.setParameter("from", from);
        if (to != null) query.setParameter("to", to);

        return query.setFirstResult(page * size)
                .setMaxResults(size)
                .getResultList();
    }

    @Transactional
    public long count(
            Long userId,
            Integer version,
            Boolean hit,
            Instant from,
            Instant to) {

        StringBuilder jpql = new StringBuilder(
                "SELECT COUNT(c) FROM CheckResult c WHERE c.user.id = :userId"
        );

        if (version != null) {
            jpql.append(" AND c.areaVersion.versionNumber = :version");
        }
        if (hit != null) {
            jpql.append(" AND c.hit = :hit");
        }
        if (from != null) {
            jpql.append(" AND c.createdAt >= :from");
        }
        if (to != null) {
            jpql.append(" AND c.createdAt <= :to");
        }

        TypedQuery<Long> query = entityManager.createQuery(
                jpql.toString(), Long.class
        );

        query.setParameter("userId", userId);

        if (version != null) query.setParameter("version", version);
        if (hit != null) query.setParameter("hit", hit);
        if (from != null) query.setParameter("from", from);
        if (to != null) query.setParameter("to", to);

        return query.getSingleResult();
    }

    @Transactional
    public void exportCsv(Long userId, PrintWriter writer) {
        Instant lastCreatedAt = null;
        Long lastId = null;

        writer.write('\uFEFF');
        writer.println("id,x,y,r,hit,created_at");

        while (true) {
            List<CheckResult> results;

            if (lastCreatedAt == null) {
                results = entityManager.createQuery(
                                "SELECT c FROM CheckResult c WHERE c.user.id = :userId ORDER BY c.createdAt DESC, c.id DESC",
                                CheckResult.class)
                        .setParameter("userId", userId)
                        .setMaxResults(500)
                        .getResultList();
            } else {
                results = entityManager.createQuery(
                                "SELECT c FROM CheckResult c WHERE c.user.id = :userId AND (c.createdAt < :createdAt OR (c.createdAt = :createdAt AND c.id < :id)) ORDER BY c.createdAt DESC, c.id DESC",
                                CheckResult.class)
                        .setParameter("userId", userId)
                        .setParameter("createdAt", lastCreatedAt)
                        .setParameter("id", lastId)
                        .setMaxResults(500)
                        .getResultList();
            }

            if (results.isEmpty()) break;

            for (CheckResult result : results) {
                writer.println(
                        result.getId() + "," +
                                result.getX() + "," +
                                result.getY() + "," +
                                result.getR() + "," +
                                result.isHit() + "," +
                                result.getCreatedAt()
                );
            }

            CheckResult last = results.get(results.size() - 1);
            lastCreatedAt = last.getCreatedAt();
            lastId = last.getId();

            if (results.size() < 500) break;
        }

        writer.flush();
    }
}
