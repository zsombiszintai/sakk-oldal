package com.sakkoldal.backend.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import com.sakkoldal.backend.model.enums.*;

@Entity
@Table(name = "games", indexes = {
        @Index(name = "idx_games_white_player", columnList = "white_user_id"),
        @Index(name = "idx_games_black_player", columnList = "black_user_id")
})
@Getter
@Setter
public class GameEntity {
    public static final String STANDARD_INITIAL_FEN =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "white_user_id", nullable = true)
    private UserEntity whitePlayer;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "black_user_id", nullable = true)
    private UserEntity blackPlayer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GameStatus status = GameStatus.WAITING;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private GameResult result;

    @Enumerated(EnumType.STRING)
    @Column(length = 40)
    private TerminationReason terminationReason;

    @Column(nullable = false, length = 100)
    private String initialFen = STANDARD_INITIAL_FEN;

    @Column(nullable = false, length = 100)
    private String currentFen = STANDARD_INITIAL_FEN;

    @Column(nullable = false)
    private Long initialTimeMs;

    @Column(nullable = false)
    private Long incrementMs = 0L;

    @Column(nullable = false)
    private Long whiteRemainingMs;

    @Column(nullable = false)
    private Long blackRemainingMs;

    private Instant turnStartedAt;

    @Column(nullable = false)
    private boolean rated;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private RatingCategory ratingCategory;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "draw_offered_by", nullable = true)
    private UserEntity drawOfferedBy;

    private Instant startedAt;
    private Instant finishedAt;
    private Instant lastSeen;
    private String inviteCode;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
