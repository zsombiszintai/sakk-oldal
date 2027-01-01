package com.sakkoldal.backend.api;

import com.sakkoldal.backend.model.dto.PlayerStatistics;
import com.sakkoldal.backend.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {
    private final StatisticsService service;
    private final CurrentUser user;

    @GetMapping
    public PlayerStatistics stats(@AuthenticationPrincipal Jwt jwt) {
        return service.stats(user.subject(jwt));
    }
}
