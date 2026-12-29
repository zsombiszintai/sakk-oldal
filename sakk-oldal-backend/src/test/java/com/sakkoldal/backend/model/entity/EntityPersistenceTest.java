package com.sakkoldal.backend.model.entity;

import com.sakkoldal.backend.model.enums.RatingCategory;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class EntityPersistenceTest {
    @Autowired
    private TestEntityManager em;

    @Test
    void persistsGameHistoryAndRatingChanges() {
        UserEntity white = user("white");
        UserEntity black = user("black");
        GameEntity game = game();
        game.setWhitePlayer(white);
        game.setBlackPlayer(black);
        em.persist(game);

        GameMoveEntity move = move(game);
        em.persist(move);
        UserRatingEntity rating = rating(white);
        em.persist(rating);
        GameRatingChangeEntity change = change(game, white);
        em.persistAndFlush(change);
        em.clear();

        assertThat(em.find(GameMoveEntity.class, move.getId()).getGame().getId()).isEqualTo(game.getId());
        assertThat(em.find(GameMoveEntity.class, move.getId()).getCreatedAt()).isNotNull();
        assertThat(em.find(GameRatingChangeEntity.class, change.getId()).getUser().getKeycloakSub()).isEqualTo("white");
        assertThat(em.find(UserRatingEntity.class, rating.getId()).getVersion()).isNotNull();
        assertThat(em.find(GameEntity.class, game.getId()).getVersion()).isNotNull();
    }

    @Test
    void rejectsDuplicatePlyInSameGame() {
        GameEntity game = em.persist(game());
        em.persistAndFlush(move(game));
        assertThatThrownBy(() -> em.persistAndFlush(move(game))).isInstanceOf(PersistenceException.class);
    }

    @Test
    void rejectsDuplicateRatingCategoryForUser() {
        UserEntity user = user("white");
        em.persistAndFlush(rating(user));
        assertThatThrownBy(() -> em.persistAndFlush(rating(user))).isInstanceOf(PersistenceException.class);
    }

    @Test
    void rejectsDuplicateRatingChangeForGameAndUser() {
        UserEntity user = user("white");
        GameEntity game = em.persist(game());
        em.persistAndFlush(change(game, user));
        assertThatThrownBy(() -> em.persistAndFlush(change(game, user))).isInstanceOf(PersistenceException.class);
    }

    @Test
    void rejectsDuplicateKeycloakSubject() {
        user("same-subject");
        UserEntity duplicate = new UserEntity();
        duplicate.setKeycloakSub("same-subject");
        duplicate.setUsername("different-name");
        assertThatThrownBy(() -> em.persistAndFlush(duplicate)).isInstanceOf(PersistenceException.class);
    }

    private UserEntity user(String subject) {
        UserEntity user = new UserEntity();
        user.setKeycloakSub(subject);
        user.setUsername(subject);
        return em.persistAndFlush(user);
    }

    private GameEntity game() {
        GameEntity game = new GameEntity();
        game.setInitialTimeMs(300_000L);
        game.setWhiteRemainingMs(300_000L);
        game.setBlackRemainingMs(300_000L);
        return game;
    }

    private GameMoveEntity move(GameEntity game) {
        GameMoveEntity move = new GameMoveEntity();
        move.setGame(game);
        move.setPly(1);
        move.setUci("e2e4");
        move.setSan("e4");
        move.setFenAfter("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1");
        move.setWhiteRemainingMs(299_000L);
        move.setBlackRemainingMs(300_000L);
        return move;
    }

    private UserRatingEntity rating(UserEntity user) {
        UserRatingEntity rating = new UserRatingEntity();
        rating.setUser(user);
        rating.setCategory(RatingCategory.BLITZ);
        return rating;
    }

    private GameRatingChangeEntity change(GameEntity game, UserEntity user) {
        GameRatingChangeEntity change = new GameRatingChangeEntity();
        change.setGame(game);
        change.setUser(user);
        change.setRatingBefore(1200);
        change.setRatingAfter(1216);
        change.setDelta(16);
        return change;
    }
}
