package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;


public interface GameMoveRepository extends JpaRepository<GameMoveEntity, Long> {
    List<GameMoveEntity> findByGameOrderByPly(GameEntity game);
}
