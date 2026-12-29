package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.List;
import com.sakkoldal.backend.model.enums.*;
import java.time.Instant;
import org.springframework.data.jpa.repository.EntityGraph;

public interface GameRepository extends JpaRepository<GameEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GameEntity> findLockedById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GameEntity> findFirstByStatusAndLastSeenGreaterThanEqualAndInviteCodeOrderById(
            GameStatus status, Instant cutoff, String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GameEntity> findFirstByStatusAndLastSeenGreaterThanEqualAndInviteCodeIsNullAndInitialTimeMsAndIncrementMsOrderById(
            GameStatus status, Instant cutoff, Long initialTimeMs, Long incrementMs);

    long countByWhitePlayerAndStatusAndResult(UserEntity player, GameStatus status, GameResult result);
    long countByBlackPlayerAndStatusAndResult(UserEntity player, GameStatus status, GameResult result);

    @EntityGraph(attributePaths = {"whitePlayer","blackPlayer"})
    List<GameEntity> findTop10ByWhitePlayerAndStatusOrBlackPlayerAndStatusOrderByFinishedAtDescIdDesc(
            UserEntity white, GameStatus whiteStatus, UserEntity black, GameStatus blackStatus);
}
