
package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import org.example.entity.AreaVersion;

@ApplicationScoped
public class AreaCheckService {

    public boolean checkHit(double x, double y, double r, AreaVersion version) {
        if (!Double.isFinite(x) || !Double.isFinite(y)
                || !Double.isFinite(r) || r <= 0) {
            throw new IllegalArgumentException("Некорректные координаты или радиус");
        }

        double translatedX = x - version.getOffsetX();
        double translatedY = y - version.getOffsetY();

        double angle = Math.toRadians(version.getRotationDegrees());

        double localX = translatedX * Math.cos(angle)
                + translatedY * Math.sin(angle);

        double localY = -translatedX * Math.sin(angle)
                + translatedY * Math.cos(angle);

        if (localX >= 0 && localY >= 0) {
            return localX <= r && localY <= r / 2;
        }

        if (localX <= 0 && localY >= 0) {
            return false;
        }

        if (localX <= 0 && localY <= 0) {
            return localX * localX + localY * localY <= r * r;
        }

        if (localX >= 0 && localY <= 0) {
            return 2 * localX - localY <= r;
        }

        return false;
    }
}
