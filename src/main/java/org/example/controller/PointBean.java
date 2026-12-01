
package org.example.controller;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.example.entity.AreaVersion;
import org.example.entity.CheckResult;
import org.example.service.AreaVersionService;
import org.example.service.CheckResultService;

import java.io.Serializable;

@Named
@ViewScoped
public class PointBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private AuthBean authBean;

    @Inject
    private AreaVersionService areaVersionService;

    @Inject
    private CheckResultService checkResultService;

    private String x = "0";
    private String y = "0";
    private String r = "1";
    private String message = "";

    private double offsetX;
    private double offsetY;
    private double rotationDegrees;
    private int versionNumber;

    @PostConstruct
    public void init() {
        updateArea();
    }

    public void check() {
        try {
            if (!authBean.isAuthenticated()) {
                throw new IllegalArgumentException("Необходимо войти в аккаунт");
            }

            double pointX = Double.parseDouble(x);
            double pointY = Double.parseDouble(y);
            double radius = Double.parseDouble(r);

            if (!Double.isFinite(pointX) || !Double.isFinite(pointY)
                    || !Double.isFinite(radius)) {
                throw new IllegalArgumentException("Координаты должны быть числами");
            }

            if (pointX < -2 || pointX > 2
                    || Math.abs(pointX * 2 - Math.rint(pointX * 2)) > 0.000001) {
                throw new IllegalArgumentException("X должен быть от -2 до 2 с шагом 0.5");
            }

            if (pointY <= -5 || pointY >= 3) {
                throw new IllegalArgumentException("Y должен быть больше -5 и меньше 3");
            }

            pointY = Math.max(-4.5, Math.min(2.5, Math.round(pointY * 2) / 2.0));

            if (radius != 1 && radius != 1.5 && radius != 2
                    && radius != 2.5 && radius != 3) {
                throw new IllegalArgumentException("Недопустимый радиус");
            }

            AreaVersion areaVersion = areaVersionService.getCurrentVersion();

            CheckResult result = checkResultService.checkAndSave(
                    authBean.getUserId(),
                    areaVersion.getId(),
                    pointX,
                    pointY,
                    radius
            );

            x = Double.toString(pointX);
            y = Double.toString(pointY);
            message = (result.isHit() ? "Попадание" : "Промах")
                    + ". Версия области: " + areaVersion.getVersionNumber();

            updateArea();

        } catch (IllegalArgumentException e) {
            message = e.getMessage();
        }
    }

    private void updateArea() {
        AreaVersion areaVersion = areaVersionService.getCurrentVersion();

        offsetX = areaVersion.getOffsetX();
        offsetY = areaVersion.getOffsetY();
        rotationDegrees = areaVersion.getRotationDegrees();
        versionNumber = areaVersion.getVersionNumber();
    }

    public String getX() {
        return x;
    }

    public void setX(String x) {
        this.x = x;
    }

    public String getY() {
        return y;
    }

    public void setY(String y) {
        this.y = y;
    }

    public String getR() {
        return r;
    }

    public void setR(String r) {
        this.r = r;
    }

    public String getMessage() {
        return message;
    }

    public double getOffsetX() {
        return offsetX;
    }

    public double getOffsetY() {
        return offsetY;
    }

    public double getRotationDegrees() {
        return rotationDegrees;
    }

    public int getVersionNumber() {
        return versionNumber;
    }
}
