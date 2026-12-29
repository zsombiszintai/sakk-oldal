package com.sakkoldal.backend.service;

import com.sakkoldal.backend.model.entity.*;
import com.sakkoldal.backend.model.enums.*;
import com.sakkoldal.backend.repository.*;
import lombok.RequiredArgsConstructor;
import static com.sakkoldal.backend.model.enums.GameStatus.FINISHED;
import static com.sakkoldal.backend.model.enums.GameResult.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PlayerService {
    private final GameRepository games;
    private final UserRepository users;
    private final LobbyLockRepository lobby;
    private final GameRatingChangeRepository changes;
    private final UserRatingRepository ratingsRepository;

    private void record(GameEntity game, UserRatingEntity rating, int delta) {
        var change = new GameRatingChangeEntity();
        change.setGame(game);
        change.setUser(rating.getUser());
        change.setRatingBefore(rating.getRating());
        change.setDelta(delta);
        rating.setRating(rating.getRating()+delta);
        rating.setGamesPlayed(rating.getGamesPlayed()+1);
        ratingsRepository.save(rating);
        change.setRatingAfter(rating.getRating());
        changes.save(change);
    }

    public RatingCategory category(GameEntity game) {
        long seconds = (game.getInitialTimeMs()+40*game.getIncrementMs())/1000;
        return seconds < 180 ? RatingCategory.BULLET : seconds < 600 ? RatingCategory.BLITZ : RatingCategory.RAPID;
    }

    private UserRatingEntity rating(List<UserRatingEntity> all, UserEntity user, RatingCategory category) {
        for (var entry : all)
            if (entry.getUser().getId().equals(user.getId()) && entry.getCategory() == category) return entry;
        var entry = new UserRatingEntity();
        entry.setCategory(category);
        entry.setUser(user);
        return entry;
    }

    public record Ratings(int w, int b, RatingCategory category) {}

    public Ratings ratings(GameEntity game, boolean finishedNow) {
        var category = category(game);
        var all = ratingsRepository.findByCategoryAndUserIn(category,List.of(game.getWhitePlayer(),game.getBlackPlayer()));
        var white = rating(all,game.getWhitePlayer(),category);
        var black = rating(all,game.getBlackPlayer(),category);
        if (finishedNow && game.isRated()) {
            double expected = 1 / (1 + Math.pow(10,(black.getRating()-white.getRating())/400.0));
            double score = switch (game.getResult()) {
                case WHITE_WIN -> 1;
                case BLACK_WIN -> 0;
                case DRAW -> 0.5;
            };
            int delta = (int)Math.round(32*(score-expected));
            record(game,white,delta);
            record(game,black,-delta);
        }
        return new Ratings(white.getRating(),black.getRating(),category);
    }

    private String outcome(GameResult result, boolean white) {
        if (result == GameResult.DRAW) return "draw";
        return (result == GameResult.WHITE_WIN) == white ? "win" : "loss";
    }

    private long count(UserEntity user, GameResult white, GameResult black) {
        return games.countByWhitePlayerAndStatusAndResult(user,FINISHED,white)
                + games.countByBlackPlayerAndStatusAndResult(user,FINISHED,black);
    }

    public record Recent(Long id, String date, String opponent, boolean white, String control,
                         String outcome, Integer delta, Integer opponentRating) {}

    @Transactional
    public Map<String,Object> profile(String subject, String username) {
        var user = users.findByKeycloakSub(subject).orElse(null);
        if (user == null && username != null && !username.isBlank()) {
            lobby.findLockedById(1).orElseThrow();
            user = users.findByKeycloakSub(subject).orElseGet(() -> {
                var player = new UserEntity();
                player.setKeycloakSub(subject);
                player.setUsername(username);
                return users.save(player);
            });
        }
        return statistics(user);
    }

    @Transactional(readOnly = true)
    public Map<String,Object> profileByUsername(String username) {
        return statistics(users.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }

    private Map<String,Object> statistics(UserEntity user) {
        var ratings = new EnumMap<RatingCategory,Integer>(RatingCategory.class);
        var totals = new HashMap<>(Map.of("win",0L,"draw",0L,"loss",0L));
        var recent = new ArrayList<Recent>();
        var all = user == null ? List.<UserRatingEntity>of() : ratingsRepository.findByUser(user);
        for (var category : RatingCategory.values())
            ratings.put(category,rating(all,user,category).getRating());
        if (user != null) {
            totals.put("win",count(user,WHITE_WIN,BLACK_WIN));
            totals.put("draw",count(user,DRAW,DRAW));
            totals.put("loss",count(user,BLACK_WIN,WHITE_WIN));
            var history = games.findTop10ByWhitePlayerAndStatusOrBlackPlayerAndStatusOrderByFinishedAtDescIdDesc(
                    user,FINISHED,user,FINISHED);
            var deltas = new HashMap<Long,Integer>();
            var opponents = new HashMap<Long,Integer>();
            for (var change : changes.findByGameIn(history)) {
                if (change.getUser().getId().equals(user.getId()))
                    deltas.put(change.getGame().getId(),change.getDelta());
                else opponents.put(change.getGame().getId(),change.getRatingBefore());
            }
            for (var g : history) {
                boolean white = user.getId().equals(g.getWhitePlayer().getId());
                var opponent = white ? g.getBlackPlayer() : g.getWhitePlayer();
                recent.add(new Recent(g.getId(),g.getFinishedAt().toString(),opponent.getUsername(),white,
                        g.getInitialTimeMs()/60000 + "+" + g.getIncrementMs()/1000,
                        outcome(g.getResult(),white),deltas.get(g.getId()),opponents.get(g.getId())));
            }
        }
        return Map.of("ratings",ratings,"totals",totals,"recent",recent);
    }
}
