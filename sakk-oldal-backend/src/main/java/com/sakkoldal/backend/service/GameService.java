package com.sakkoldal.backend.service;

import com.sakkoldal.backend.client.ChessRules;
import com.sakkoldal.backend.model.dto.GameCommand;
import com.sakkoldal.backend.model.entity.*;
import com.sakkoldal.backend.model.enums.*;
import com.sakkoldal.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static com.sakkoldal.backend.model.enums.GameStatus.*;
import static com.sakkoldal.backend.model.enums.GameResult.*;
import static com.sakkoldal.backend.model.enums.TerminationReason.*;

@Service
@RequiredArgsConstructor
public class GameService {
    private final GameRepository games;
    private final ChessRules rules;

    private final PlayerService players;

    private final LobbyLockRepository lobby;
    private final UserRepository users;
    private final GameMoveRepository moves;

    public record ReplayMove(int ply, String san, String uci, String fenAfter,
                             long whiteRemainingMs, long blackRemainingMs) {}

    public record Replay(long id, String white, String black, String initialFen,
                         GameResult result, TerminationReason reason, List<ReplayMove> moves) {}

    @Transactional(readOnly = true)
    public Replay replay(String subject, long id) {
        var game = games.findById(id)
                .filter(g -> g.getStatus() == FINISHED)
                .filter(g -> subject.equals(g.getWhitePlayer().getKeycloakSub())
                          || subject.equals(g.getBlackPlayer().getKeycloakSub()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var history = moves.findByGameOrderByPly(game).stream()
                .map(m -> new ReplayMove(m.getPly(), m.getSan(), m.getUci(), m.getFenAfter(),
                        m.getWhiteRemainingMs(), m.getBlackRemainingMs()))
                .toList();
        return new Replay(id, game.getWhitePlayer().getUsername(), game.getBlackPlayer().getUsername(),
                game.getInitialFen(), game.getResult(), game.getTerminationReason(), history);
    }

    @Transactional
    public Map<String,Object> play(String subject, String username, GameCommand cmd) {
        boolean match = Set.of("find","join","host").contains(Objects.toString(cmd.action(),""));
        if (match) lobby.findLockedById(1).orElseThrow();
        var user = users.findByKeycloakSub(subject).orElse(null);
        if (user == null) {
            if (!match) return Map.of();
            user = new UserEntity();
            user.setKeycloakSub(subject);
            user.setUsername(username);
            users.save(user);
        }
        var game = user.getCurrentGameId() == null ? null :
                games.findLockedById(user.getCurrentGameId()).orElseThrow();
        Instant now = Instant.now();
        if (game != null && game.getStatus() == WAITING) {
            if ("cancel".equals(cmd.action()) || game.getLastSeen().isBefore(now.minusSeconds(30))) {
                game.setStatus(CANCELLED);
                user.setCurrentGameId(null);
                game = null;
            } else if (game.getLastSeen().isBefore(now.minusSeconds(3))) game.setLastSeen(now);
        }
        if (game == null && match) {
            game = pair(user,cmd,now);
            if (game == null) return Map.of("error","A szoba nem található vagy már megtelt.");
            user.setCurrentGameId(game.getId());
        }
        if (game == null) return Map.of();
        String control = game.getInitialTimeMs()/60000 + "+" + game.getIncrementMs()/1000;
        if (game.getStatus() == WAITING)
            return Map.of("waiting",true,"control",control,"code",Objects.toString(game.getInviteCode(),""));
        if (game.getStatus() == FINISHED && "leave".equals(cmd.action()) && game.getId().toString().equals(cmd.id())) {
            user.setCurrentGameId(null);
            return Map.of();
        }
        return playGame(user,game,cmd,now,control);
    }

    private GameEntity pair(UserEntity user, GameCommand cmd, Instant now) {
        if (cmd.control() == null || !cmd.control().matches("(1|3|5|10)\\+[025]"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        long initial = Long.parseLong(cmd.control().split("[+]")[0])*60000;
        long bonus = Long.parseLong(cmd.control().split("[+]")[1])*1000;
        boolean join = "join".equals(cmd.action());
        if (!"host".equals(cmd.action())) {
            if (join && (cmd.code() == null || !cmd.code().matches("[A-F0-9]{10}"))) return null;
            var cutoff = now.minusSeconds(30);
            var rival = (join
                    ? games.findFirstByStatusAndLastSeenGreaterThanEqualAndInviteCodeOrderById(WAITING,cutoff,cmd.code())
                    : games.findFirstByStatusAndLastSeenGreaterThanEqualAndInviteCodeIsNullAndInitialTimeMsAndIncrementMsOrderById(
                            WAITING,cutoff,initial,bonus)).orElse(null);
            if (rival != null) {
                if (ThreadLocalRandom.current().nextBoolean()) {
                    rival.setBlackPlayer(rival.getWhitePlayer());
                    rival.setWhitePlayer(user);
                } else rival.setBlackPlayer(user);
                rival.setStatus(ACTIVE);
                rival.setRated(!join);
                rival.setRatingCategory(players.category(rival));
                rival.setStartedAt(now);
                rival.setTurnStartedAt(now);
                return rival;
            }
            if (join) return null;
        }
        var g = new GameEntity();
        g.setInitialTimeMs(initial);
        g.setIncrementMs(bonus);
        g.setWhiteRemainingMs(initial);
        g.setBlackRemainingMs(initial);
        g.setWhitePlayer(user);
        g.setLastSeen(now);
        if ("host".equals(cmd.action()))
            g.setInviteCode(UUID.randomUUID().toString().replace("-","").substring(0,10).toUpperCase(Locale.ROOT));
        games.save(g);
        return g;
    }

    private Map<String,Object> playGame(UserEntity user, GameEntity g, GameCommand cmd, Instant now, String control) {
        boolean white = g.getWhitePlayer().getId().equals(user.getId());
        var opponent = white ? g.getBlackPlayer() : g.getWhitePlayer();
        var history = moves.findByGameOrderByPly(g);
        boolean turn = history.size()%2 == 0;
        long w = g.getWhiteRemainingMs(), b = g.getBlackRemainingMs();
        String error = "";
        boolean active = g.getStatus() == ACTIVE;
        if (active) {
            long elapsed = Math.max(0, Duration.between(g.getTurnStartedAt(),now).toMillis());
            if (turn) w = Math.max(0,w-elapsed);
            else b = Math.max(0,b-elapsed);
            if (w == 0 || b == 0) finish(g,turn ? BLACK_WIN : WHITE_WIN,TIMEOUT,now);
            else if (g.getId().toString().equals(cmd.id())) {
                if ("resign".equals(cmd.action())) finish(g,white ? BLACK_WIN : WHITE_WIN,RESIGNATION,now);
                if ("move".equals(cmd.action())) {
                    if (turn != white || !Objects.equals(cmd.ply(),history.size()))
                        error = "Az állás megváltozott.";
                    else if (cmd.from() == null || cmd.to() == null || cmd.promotion() == null)
                        error = "Hibás lépés.";
                    else {
                        var move = rules.evaluate(g.getCurrentFen(),cmd.from(),cmd.to(),cmd.promotion());
                        if (!move.legal()) error = "Szabálytalan lépés.";
                        else {
                            if (white) w += g.getIncrementMs();
                            else b += g.getIncrementMs();
                            saveMove(g,history,move,w,b,white);
                        }
                    }
                }
            }
            if (g.getStatus() == FINISHED) {
                g.setWhiteRemainingMs(w);
                g.setBlackRemainingMs(b);
            }
        }
        var ratings = players.ratings(g,active && g.getStatus() == FINISHED);
        return Map.of("control",control,"error",error,"game",Map.of(
                "ratings",ratings, "rated",g.isRated(),
                "id",g.getId().toString(),"color",white ? "w" : "b","opponent",opponent.getUsername(),
                "fen",g.getCurrentFen(),"moves",history.stream().map(GameMoveEntity::getSan).toList(),
                "lastMove",history.isEmpty() ? "" : history.get(history.size()-1).getUci(),
                "time",Map.of("w",w,"b",b),"result",result(g)));
    }

    private void saveMove(GameEntity g, List<GameMoveEntity> history, ChessRules.Move move,
                          long w, long b, boolean white) {
        var next = new GameMoveEntity();
        next.setGame(g);
        next.setPly(history.size()+1);
        next.setSan(move.san());
        next.setUci(move.uci());
        next.setFenAfter(move.fen());
        next.setWhiteRemainingMs(w);
        next.setBlackRemainingMs(b);
        moves.save(next);
        history.add(next);
        g.setCurrentFen(move.fen());
        g.setWhiteRemainingMs(w);
        g.setBlackRemainingMs(b);
        Instant now = Instant.now();
        g.setTurnStartedAt(now);
        if (move.reason() == CHECKMATE) finish(g,white ? WHITE_WIN : BLACK_WIN,CHECKMATE,now);
        else if (move.reason() != null) finish(g,DRAW,move.reason(),now);
        else {
            String key = position(move.fen());
            long repeats = history.stream().filter(m -> position(m.getFenAfter()).equals(key)).count();
            if (position(g.getInitialFen()).equals(key)) repeats++;
            if (repeats >= 3) finish(g,DRAW,THREEFOLD_REPETITION,now);
        }
    }

    private String position(String fen) {
        return fen.substring(0,fen.lastIndexOf(' ',fen.lastIndexOf(' ')-1));
    }

    private void finish(GameEntity g, GameResult result, TerminationReason reason, Instant now) {
        g.setStatus(FINISHED);
        g.setResult(result);
        g.setTerminationReason(reason);
        g.setFinishedAt(now);
    }

    private String result(GameEntity g) {
        if (g.getStatus() != FINISHED) return "";
        if (g.getResult() == DRAW) return g.getTerminationReason() == STALEMATE ? "Döntetlen – patt." : "Döntetlen.";
        return (g.getResult() == WHITE_WIN ? "Világos" : "Sötét") + switch (g.getTerminationReason()) {
            case TIMEOUT -> " nyert idővel.";
            case CHECKMATE -> " nyert mattal.";
            default -> " nyert feladással.";
        };
    }
}
