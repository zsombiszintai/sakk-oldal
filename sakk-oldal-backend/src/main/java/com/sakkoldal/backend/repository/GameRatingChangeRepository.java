package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;


public interface GameRatingChangeRepository extends JpaRepository<GameRatingChangeEntity, Long> {
    List<GameRatingChangeEntity> findByGameIn(List<GameEntity> games);
}
