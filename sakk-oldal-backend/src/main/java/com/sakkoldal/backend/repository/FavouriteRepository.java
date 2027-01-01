package com.sakkoldal.backend.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FavouriteRepository {
    private final JdbcClient db;

    public void add(long user, long game) {
        db.sql("insert into favorites(user_id,game_id) values (?,?)").params(user, game).update();
    }

    public void remove(long user, long game) {
        db.sql("delete from favorites where user_id=? and game_id=?").params(user, game).update();
    }
}
