package com.sakkoldal.backend.api;

import com.sakkoldal.backend.service.GameService;
import com.sakkoldal.backend.model.dto.GameCommand;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class GameController {
    private final GameService games;
    private final CurrentUser currentUser;

    @GetMapping("/api/games/{id}/replay")
    public GameService.Replay replay(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return games.replay(currentUser.subject(jwt), id);
    }

    @PostMapping("/api/game")
    public Map<String,Object> play(@AuthenticationPrincipal Jwt jwt, @RequestBody GameCommand cmd) {
        return games.play(currentUser.subject(jwt), Objects.toString(jwt.getClaimAsString("preferred_username"), jwt.getSubject()), cmd);
    }
}
