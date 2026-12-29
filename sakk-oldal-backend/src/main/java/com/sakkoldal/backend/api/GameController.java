package com.sakkoldal.backend.api;

import com.sakkoldal.backend.model.dto.GameCommand;
import com.sakkoldal.backend.service.GameService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import java.util.Objects;

@RestController
public class GameController {
    private final GameService games;
    private final String clientId;

    public GameController(GameService games, @Value("${SAKK_CLIENT_ID:sakk-frontend}") String clientId) {
        this.games = games;
        this.clientId = clientId;
    }

    @PostMapping("/api/game")
    public Map<String,Object> play(@AuthenticationPrincipal Jwt jwt, @RequestBody GameCommand cmd) {
        if (jwt.getSubject() == null || !clientId.equals(jwt.getClaimAsString("azp"))
                || !"Bearer".equals(jwt.getClaimAsString("typ")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return games.play(jwt.getSubject(), Objects.toString(jwt.getClaimAsString("preferred_username"), jwt.getSubject()), cmd);
    }
}
