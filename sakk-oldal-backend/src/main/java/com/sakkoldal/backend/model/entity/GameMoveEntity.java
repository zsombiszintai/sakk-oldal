package com.sakkoldal.backend.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "game_moves", uniqueConstraints =
        @UniqueConstraint(name = "uk_game_moves_game_ply", columnNames = {"game_id", "ply"}))
@Getter
@Setter
public class GameMoveEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false, updatable = false)
    private GameEntity game;

    @Column(nullable = false, updatable = false)
    private Integer ply;

    @Column(nullable = false, length = 5, updatable = false)
    private String uci;

    @Column(nullable = false, length = 20, updatable = false)
    private String san;

    @Column(nullable = false, length = 100, updatable = false)
    private String fenAfter;

    @Column(nullable = false, updatable = false)
    private Long whiteRemainingMs;

    @Column(nullable = false, updatable = false)
    private Long blackRemainingMs;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
