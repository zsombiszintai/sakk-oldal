package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;


public interface LobbyLockRepository extends JpaRepository<LobbyLock, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LobbyLock> findLockedById(Integer id);
}
