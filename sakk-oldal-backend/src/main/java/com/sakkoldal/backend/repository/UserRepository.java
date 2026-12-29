package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;


public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    java.util.List<UserEntity> findByKeycloakSubOrUsernameOrderById(String subject, String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserEntity> findByKeycloakSub(String subject);
}
