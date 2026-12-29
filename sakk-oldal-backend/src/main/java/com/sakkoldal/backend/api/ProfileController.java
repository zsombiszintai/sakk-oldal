package com.sakkoldal.backend.api;

import com.sakkoldal.backend.service.PlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ProfileController {
    private final PlayerService players;
    private final CurrentUser currentUser;

    @GetMapping("/api/profile")
    public Map<String,Object> profile(@AuthenticationPrincipal Jwt jwt) {
        return players.profile(currentUser.subject(jwt));
    }
}
