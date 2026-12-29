package com.sakkoldal.backend.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import com.sakkoldal.backend.model.enums.RatingCategory;

@Entity
@Table(name = "user_ratings", uniqueConstraints =
        @UniqueConstraint(name = "uk_user_ratings_user_category", columnNames = {"user_id", "category"}))
@Getter
@Setter
public class UserRatingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RatingCategory category;

    @Column(nullable = false)
    private Integer rating = 1200;

    @Column(nullable = false)
    private Integer gamesPlayed = 0;

    @Version
    private Long version;
}
