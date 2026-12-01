package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.example.entity.User;
import org.example.entity.UserRole;

import java.util.Locale;

@ApplicationScoped
public class UserService {

    @PersistenceContext(unitName = "lab3PU")
    private EntityManager entityManager;

    @Inject
    private PasswordService passwordService;

    @Transactional
    public User register(String username, String password) {
        String normalizedUsername = normalizeUsername(username);

        if (normalizedUsername.length() < 3 || normalizedUsername.length() > 50) {
            throw new IllegalArgumentException(
                    "Логин должен содержать от 3 до 50 символов"
            );
        }

        if (password == null || password.length() < 8 || password.length() > 128) {
            throw new IllegalArgumentException(
                    "Пароль должен содержать от 8 до 128 символов"
            );
        }

        Long existingUsers = entityManager.createQuery(
                        "SELECT COUNT(u) FROM User u WHERE u.username = :username",
                        Long.class
                )
                .setParameter("username", normalizedUsername)
                .getSingleResult();

        if (existingUsers > 0) {
            throw new IllegalArgumentException("Такой логин уже занят");
        }

        User user = new User(
                normalizedUsername,
                passwordService.hash(password),
                UserRole.USER
        );

        entityManager.persist(user);
        entityManager.flush();

        return user;
    }

    @Transactional
    public User authenticate(String username, String password) {
        if (username == null || password == null) {
            return null;
        }

        String normalizedUsername = normalizeUsername(username);

        User user = entityManager.createQuery(
                        "SELECT u FROM User u WHERE u.username = :username",
                        User.class
                )
                .setParameter("username", normalizedUsername)
                .getResultStream()
                .findFirst()
                .orElse(null);

        if (user == null) {
            return null;
        }

        if (!passwordService.verify(password, user.getPasswordHash())) {
            return null;
        }

        return user;
    }

    private String normalizeUsername(String username) {
        if (username == null) {
            throw new IllegalArgumentException("Введите логин");
        }

        return username.trim().toLowerCase(Locale.ROOT);
    }
}