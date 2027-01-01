package com.sakkoldal.backend.api;

import com.sakkoldal.backend.model.dto.GameFilter;
import com.sakkoldal.backend.model.dto.GamePage;
import com.sakkoldal.backend.model.dto.Replay;
import com.sakkoldal.backend.service.GameHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
public class GameHistoryController {
    private final GameHistoryService service;
    private final CurrentUser user;

    @GetMapping
    public GamePage games(@AuthenticationPrincipal Jwt jwt, @ModelAttribute GameFilter filter) {
        return service.list(user.subject(jwt), filter);
    }

    @GetMapping({"/{id}", "/{id}/replay"})
    public Replay replay(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return service.replay(user.subject(jwt), id);
    }
}
