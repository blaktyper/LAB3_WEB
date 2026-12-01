package org.example.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "area_draft")
public class AreaDraft {

    @Id
    private Long id;

    @Column(nullable = false)
    private double offsetX;

    @Column(nullable = false)
    private double offsetY;

    @Column(nullable = false)
    private double rotationDegrees;

    @Version
    private Long lockVersion;

    @Column(nullable = false)
    private Instant updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    protected AreaDraft() {
    }

    public AreaDraft(Long id) {
        this.id = id;
        this.offsetX = 0;
        this.offsetY = 0;
        this.rotationDegrees = 0;
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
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

    public Long getLockVersion() {
        return lockVersion;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public User getUpdatedBy() {
        return updatedBy;
    }

    public void update(
            double offsetX,
            double offsetY,
            double rotationDegrees,
            User updatedBy
    ) {
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.rotationDegrees = rotationDegrees;
        this.updatedBy = updatedBy;
        this.updatedAt = Instant.now();
    }
}