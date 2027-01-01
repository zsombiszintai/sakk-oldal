package com.sakkoldal.backend.model.entity;

import com.sakkoldal.backend.model.enums.RatingCategory;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import com.sakkoldal.backend.model.enums.GameStatus;
import com.sakkoldal.backend.model.enums.GameResult;
import com.sakkoldal.backend.service.*;
import com.sakkoldal.backend.model.dto.*;
import com.sakkoldal.backend.repository.*;
import java.time.LocalDate;
import com.sakkoldal.backend.client.ChessRules;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@Import({FriendService.class, FriendRequestService.class, PlayerService.class,
        GameHistoryService.class, GameHistoryRepository.class,
        FavouriteService.class, FavouriteRepository.class, NoteService.class, NoteRepository.class,
        StatisticsService.class, StatisticsRepository.class, EntityPersistenceTest.JdbcConfig.class})
class EntityPersistenceTest {
    @org.springframework.boot.test.context.TestConfiguration
    static class JdbcConfig {
        @org.springframework.context.annotation.Bean
        org.springframework.jdbc.core.simple.JdbcClient archiveClient(javax.sql.DataSource ds) {
            return org.springframework.jdbc.core.simple.JdbcClient.create(ds);
        }
    }

    @Autowired GameHistoryService history;
    @Autowired FavouriteService favourites;
    @Autowired NoteService notes;
    @Autowired StatisticsService statistics;

    @Test
    void archiveFiltersAndKeepsNotesPrivate() {
        var a = user("anna");
        var b = user("bob");
        var g = game();
        g.setWhitePlayer(a);
        g.setBlackPlayer(b);
        g.setStatus(GameStatus.FINISHED);
        g.setFinishedAt(java.time.Instant.parse("2026-02-01T23:30:00Z"));
        g.setResult(GameResult.WHITE_WIN);
        g.setRatingCategory(RatingCategory.BLITZ);
        em.persist(g);
        em.persist(move(g));
        em.persistAndFlush(change(g,a));
        var day = LocalDate.parse("2026-02-02");
        var filter = new GameFilter("BO","win","5+0",day,day,0,1);
        assertThat(history.list("anna",filter).content()).hasSize(1);
        assertThat(history.list("bob",filter).content()).isEmpty();
        assertThat(favourites.list("anna",filter).content()).isEmpty();
        favourites.add("anna",g.getId());
        assertThat(favourites.list("anna",filter).totalElements()).isOne();
        favourites.remove("anna",g.getId());
        notes.add("anna",g.getId(),1,"first");
        assertThat(notes.notes("bob",g.getId())).isEmpty();
        long id = notes.notes("anna",g.getId()).get(0).id();
        assertThatThrownBy(() -> notes.delete("bob",id)).isInstanceOf(ResponseStatusException.class);
        notes.edit("anna",id,"edited");
        assertThat(notes.notes("anna",g.getId()).get(0).body()).isEqualTo("edited");
        notes.delete("anna",id);
        notes.add("anna",g.getId(),null,"general");
        assertThat(statistics.stats("anna").peakRating()).isEqualTo(1216);
        assertThat(statistics.stats("anna").whiteWinRate()).isEqualTo(100.0);
        assertThat(statistics.stats("bob").blackWinRate()).isZero();
        assertThat(statistics.stats("anna").longestWinStreak()).isOne();
    }
    @MockBean ChessRules rules;
    @Autowired FriendService friends;
    @Autowired FriendRequestService requests;

    @Test
    void friendshipRequiresAcceptanceAndRemovalIsMutual() {
        user("alice");
        user("bob");
        requests.send("alice", "bob");
        var first = requests.pending("bob").get(0);
        requests.resolve("bob", first.id(), false);
        em.flush();
        em.clear();
        assertThat(em.find(FriendRequestEntity.class, first.id()).isResolved()).isTrue();
        assertThat(requests.pending("alice")).isEmpty();
        assertThat(friends.list("alice")).isEmpty();
        assertThat(friends.list("bob")).isEmpty();

        requests.send("alice", "bob");
        var second = requests.pending("bob").get(0);
        em.clear();
        requests.resolve("bob", second.id(), true);
        em.flush();
        em.clear();
        assertThat(em.find(FriendRequestEntity.class, second.id()).isResolved()).isTrue();
        assertThat(friends.list("alice")).containsExactly("bob");
        assertThat(friends.list("bob")).containsExactly("alice");
        friends.remove("bob", "alice");
        em.flush();
        em.clear();
        assertThat(friends.list("alice")).isEmpty();
        assertThat(friends.list("bob")).isEmpty();
    }

    @Test
    void onlyParticipantsCanReplayFinishedGames() {
        var game = game();
        game.setWhitePlayer(user("white"));
        game.setBlackPlayer(user("black"));
        em.persist(game);
        em.persistAndFlush(move(game));
        assertThatThrownBy(() -> history.replay("white", game.getId())).isInstanceOf(ResponseStatusException.class);
        game.setStatus(GameStatus.FINISHED);
        game.setResult(GameResult.WHITE_WIN);
        game.setFinishedAt(java.time.Instant.now());
        em.flush();
        em.clear();
        assertThat(history.replay("black", game.getId()).moves()).extracting(ReplayMove::san)
                .containsExactly("e4");
        assertThatThrownBy(() -> history.replay("other", game.getId())).isInstanceOf(ResponseStatusException.class);
    }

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
