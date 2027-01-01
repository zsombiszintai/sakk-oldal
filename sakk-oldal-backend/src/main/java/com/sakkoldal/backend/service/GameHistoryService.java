package com.sakkoldal.backend.service;

import com.sakkoldal.backend.model.dto.GameFilter;
import com.sakkoldal.backend.model.dto.GamePage;
import com.sakkoldal.backend.model.dto.Replay;
import com.sakkoldal.backend.model.dto.ReplayMove;
import com.sakkoldal.backend.repository.GameHistoryRepository;
import com.sakkoldal.backend.repository.GameMoveRepository;
import com.sakkoldal.backend.repository.GameRepository;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static com.sakkoldal.backend.model.enums.GameStatus.FINISHED;
import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
public class GameHistoryService {
    private final GameHistoryRepository repository;
    private final GameRepository games;
    private final GameMoveRepository moves;

    public GamePage list(String subject, GameFilter filter) {
        return list(subject, filter, false);
    }

    GamePage list(String subject, GameFilter f, boolean favorites) {
        int page = Objects.requireNonNullElse(f.page(),0);
        int size = Objects.requireNonNullElse(f.size(),20);
        if (page < 0 || size < 1 || size > 100
                || f.result() != null && !Set.of("win","loss","draw").contains(f.result())
                || f.control() != null && !f.control().matches("[0-9]{1,5}[+][0-9]{1,5}")
                || f.from() != null && f.to() != null && f.from().isAfter(f.to()))
            throw new ResponseStatusException(BAD_REQUEST);
        return repository.list(subject,f,favorites,page,size);
    }

    long owner(String subject, long game) {
        return repository.owner(subject,game).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public Replay replay(String subject, long id) {
        var game = games.findById(id)
                .filter(g -> g.getStatus() == FINISHED)
                .filter(g -> subject.equals(g.getWhitePlayer().getKeycloakSub())
                          || subject.equals(g.getBlackPlayer().getKeycloakSub()))
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        var history = moves.findByGameOrderByPly(game).stream()
                .map(m -> new ReplayMove(m.getPly(), m.getSan(), m.getUci(), m.getFenAfter(),
                        m.getWhiteRemainingMs(), m.getBlackRemainingMs()))
                .toList();
        return new Replay(id, game.getWhitePlayer().getUsername(), game.getBlackPlayer().getUsername(),
                game.getInitialFen(), game.getResult(), game.getTerminationReason(), history);
    }
}
