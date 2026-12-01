package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.example.entity.CheckResult;

import java.util.List;

@ApplicationScoped
public class HistoryService {

    @PersistenceContext(unitName = "lab3PU")
    private EntityManager entityManager;

    @Transactional
    public List<CheckResult> findByUserId(Long userId) {
        return entityManager.createQuery(
                        "SELECT c FROM CheckResult c WHERE c.user.id = :userId ORDER BY c.createdAt DESC",
                        CheckResult.class
                )
                .setParameter("userId", userId)
                .getResultList();
    }
}