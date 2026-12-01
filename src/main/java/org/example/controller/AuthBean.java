package org.example.controller;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import org.example.entity.User;
import org.example.entity.UserRole;
import org.example.service.UserService;

import java.io.Serializable;

@Named("authBean")
@SessionScoped
public class AuthBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private UserService userService;

    private String username;
    private String password;

    private Long userId;
    private String authenticatedUsername;
    private UserRole role;

    public String login() {
        User user = userService.authenticate(username, password);

        if (user == null) {
            addMessage(
                    FacesMessage.SEVERITY_ERROR,
                    "Ошибка входа",
                    "Неверный логин или пароль"
            );
            return null;
        }

        HttpServletRequest request = (HttpServletRequest)
                FacesContext.getCurrentInstance()
                        .getExternalContext()
                        .getRequest();

        request.changeSessionId();

        userId = user.getId();
        authenticatedUsername = user.getUsername();
        role = user.getRole();

        password = null;

        return "/index?faces-redirect=true";
    }

    public String register() {
        try {
            userService.register(username, password);

            FacesContext.getCurrentInstance()
                    .getExternalContext()
                    .getFlash()
                    .setKeepMessages(true);

            addMessage(
                    FacesMessage.SEVERITY_INFO,
                    "Регистрация",
                    "Аккаунт успешно создан. Теперь войдите."
            );

            password = null;

            return "/login?faces-redirect=true";
        } catch (IllegalArgumentException exception) {
            addMessage(
                    FacesMessage.SEVERITY_ERROR,
                    "Ошибка регистрации",
                    exception.getMessage()
            );

            return null;
        }
    }

    public String logout() {
        FacesContext.getCurrentInstance()
                .getExternalContext()
                .invalidateSession();

        return "/login?faces-redirect=true";
    }

    public boolean isAuthenticated() {
        return userId != null;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    private void addMessage(
            FacesMessage.Severity severity,
            String summary,
            String detail
    ) {
        FacesContext.getCurrentInstance().addMessage(
                null,
                new FacesMessage(severity, summary, detail)
        );
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Long getUserId() {
        return userId;
    }

    public String getAuthenticatedUsername() {
        return authenticatedUsername;
    }

    public UserRole getRole() {
        return role;
    }
}