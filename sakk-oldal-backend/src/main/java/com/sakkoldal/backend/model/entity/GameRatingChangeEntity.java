package com.sakkoldal.backend.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "game_rating_changes", uniqueConstraints =
        @UniqueConstraint(name = "uk_game_rating_changes_game_user", columnNames = {"game_id", "user_id"}),
        indexes = @Index(name = "idx_game_rating_changes_user", columnList = "user_id"))
@Getter
@Setter
public class GameRatingChangeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false, updatable = false)
    private GameEntity game;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false, updatable = false)
    private Integer ratingBefore;

    @Column(nullable = false, updatable = false)
    private Integer ratingAfter;

    @Column(nullable = false, updatable = false)
    private Integer delta;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
