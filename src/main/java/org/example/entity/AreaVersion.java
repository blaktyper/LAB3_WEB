
package org.example.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "area_versions")
public class AreaVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Integer versionNumber;

    @Column(nullable = false)
    private double offsetX;

    @Column(nullable = false)
    private double offsetY;

    @Column(nullable = false)
    private double rotationDegrees;

    @Column(nullable = false)
    private Instant publishedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "published_by")
    private User publishedBy;

    protected AreaVersion() {
    }

    public AreaVersion(
            Integer versionNumber,
            double offsetX,
            double offsetY,
            double rotationDegrees,
            User publishedBy
    ) {
        this.versionNumber = versionNumber;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.rotationDegrees = rotationDegrees;
        this.publishedBy = publishedBy;
        this.publishedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Integer getVersionNumber() {
        return versionNumber;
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

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public User getPublishedBy() {
        return publishedBy;
    }
}
