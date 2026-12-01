package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class AreaCheckService {

    public boolean checkHit(double x, double y, double r) {
        if (r <= 0) {
            throw new IllegalArgumentException("Радиус должен быть положительным");
        }

        if (x >= 0 && y >= 0) {
            return x <= r && y <= r / 2;
        }

        if (x <= 0 && y >= 0) {
            return false;
        }

        if (x <= 0 && y <= 0) {
            return x * x + y * y <= r * r;
        }

        if (x >= 0 && y <= 0) {
            return 2 * x - y <= r;
        }

        return false;
    }
}