package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.dto.Note;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NoteRepository {
    private final JdbcClient db;

    public List<Note> notes(long user, long game) {
        return db.sql("select id, ply, body from game_notes where user_id=? and game_id=? order by id")
                .params(user,game).query(Note.class).list();
    }

    public void insert(long user, long game, Integer ply, String body) {
        db.sql("insert into game_notes(user_id,game_id,ply,body) values (?,?,?,?)")
                .params(user,game,ply,body).update();
    }

    private static final String OWNED = " where id=:id and user_id=(select id from users where keycloak_sub=:subject)";

    public int edit(String subject, long id, String body) {
        return db.sql("update game_notes set body=:body" + OWNED)
                .param("id", id).param("subject", subject).param("body", body).update();
    }

    public int delete(String subject, long id) {
        return db.sql("delete from game_notes" + OWNED)
                .param("id", id).param("subject", subject).update();
    }
}
