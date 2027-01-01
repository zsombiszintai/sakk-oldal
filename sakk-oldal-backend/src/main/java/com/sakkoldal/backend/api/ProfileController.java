package com.sakkoldal.backend.api;

import com.sakkoldal.backend.service.PlayerService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final PlayerService players;
    private final CurrentUser currentUser;

    @GetMapping
    public Map<String,Object> profile(@AuthenticationPrincipal Jwt jwt) {
        return players.profile(currentUser.subject(jwt), jwt.getClaimAsString("preferred_username"));
    }

    @GetMapping("/{username}")
    public Map<String,Object> player(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        currentUser.subject(jwt);
        return players.profileByUsername(username);
    }
}
