package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.entity.FriendRequestEntity;
import com.sakkoldal.backend.model.entity.UserEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

public interface FriendRequestRepository extends JpaRepository<FriendRequestEntity, Long> {
    @EntityGraph(attributePaths = {"sender", "recipient"})
    List<FriendRequestEntity> findByRecipientKeycloakSubAndResolvedFalse(String subject);

    @EntityGraph(attributePaths = {"sender", "recipient"})
    List<FriendRequestEntity> findBySenderKeycloakSubAndResolvedFalse(String subject);

    boolean existsBySenderAndRecipientAndResolvedFalse(UserEntity sender, UserEntity recipient);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FriendRequestEntity> findByIdAndRecipientKeycloakSubAndResolvedFalse(Long id, String subject);
}
