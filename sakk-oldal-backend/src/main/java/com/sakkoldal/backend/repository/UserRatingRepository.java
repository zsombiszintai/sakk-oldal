package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import com.sakkoldal.backend.model.enums.RatingCategory;

public interface UserRatingRepository extends JpaRepository<UserRatingEntity, Long> {
    List<UserRatingEntity> findByUser(UserEntity user);
    List<UserRatingEntity> findByCategoryAndUserIn(RatingCategory category, List<UserEntity> users);
}
