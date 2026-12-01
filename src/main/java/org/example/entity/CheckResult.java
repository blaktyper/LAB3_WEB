
package org.example.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "check_results")
public class CheckResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "area_version_id", nullable = false)
    private AreaVersion areaVersion;

    @Column(nullable = false)
    private double x;

    @Column(nullable = false)
    private double y;

    @Column(nullable = false)
    private double r;

    @Column(nullable = false)
    private boolean hit;

    @Column(nullable = false)
    private Instant createdAt;

    protected CheckResult() {
    }

    public CheckResult(
            User user,
            AreaVersion areaVersion,
            double x,
            double y,
            double r,
            boolean hit
    ) {
        this.user = user;
        this.areaVersion = areaVersion;
        this.x = x;
        this.y = y;
        this.r = r;
        this.hit = hit;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public AreaVersion getAreaVersion() {
        return areaVersion;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getR() {
        return r;
    }

    public boolean isHit() {
        return hit;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
