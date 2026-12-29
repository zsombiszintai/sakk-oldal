package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.entity.*;
import jakarta.persistence.*;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;
import static com.sakkoldal.backend.model.enums.GameStatus.WAITING;

@Repository
public class GameRepository {
    @PersistenceContext private EntityManager db;

    public void saveUser(UserEntity user) { db.persist(user); }
    public void saveGame(GameEntity game) { db.persist(game); }
    public void saveMove(GameMoveEntity move) { db.persist(move); }

    public GameEntity lockGame(Long id) {
        return db.find(GameEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

    public List<GameMoveEntity> history(GameEntity game) {
        return db.createQuery("from GameMoveEntity where game = :game order by ply", GameMoveEntity.class)
                .setParameter("game",game).getResultList();
    }

    public UserEntity lookup(String subject) {
        return db.createQuery("from UserEntity where keycloakSub = :sub", UserEntity.class)
                .setParameter("sub",subject).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList().stream().findFirst().orElse(null);
    }

    public void lockLobby() {
        db.createNativeQuery("select id from lobby_lock where id = 1 for update").getSingleResult();
    }

    public GameEntity waitingGame(boolean join, String code, long initial, long bonus, Instant now) {
        String condition = join ? "inviteCode = :code" :
                "inviteCode is null and initialTimeMs = :initial and incrementMs = :bonus";
        var query = db.createQuery("from GameEntity where status = :status and lastSeen >= :cutoff and "
                + condition + " order by id", GameEntity.class)
                .setParameter("status",WAITING).setParameter("cutoff",now.minusSeconds(30));
        if (join) query.setParameter("code",code);
        else query.setParameter("initial",initial).setParameter("bonus",bonus);
        return query.setMaxResults(1).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList().stream().findFirst().orElse(null);
    }
}
