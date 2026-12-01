package org.example.controller;

import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;

import java.io.Serializable;
import java.security.SecureRandom;
import java.util.Base64;

@Named
@SessionScoped
public class CsrfTokenBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final SecureRandom RANDOM = new SecureRandom();

    private String token;

    public String getToken() {
        if (token == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }

        return token;
    }

    public boolean isValid(String value) {
        return value != null && getToken().equals(value);
    }
}