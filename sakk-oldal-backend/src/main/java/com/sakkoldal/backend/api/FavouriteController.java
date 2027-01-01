package com.sakkoldal.backend.api;

import com.sakkoldal.backend.model.dto.GameFilter;
import com.sakkoldal.backend.model.dto.GamePage;
import com.sakkoldal.backend.service.FavouriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/favourites")
@RequiredArgsConstructor
public class FavouriteController {
    private final FavouriteService service;
    private final CurrentUser user;

    @GetMapping
    public GamePage list(@AuthenticationPrincipal Jwt jwt, @ModelAttribute GameFilter filter) {
        return service.list(user.subject(jwt), filter);
    }

    @PostMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.add(user.subject(jwt), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.remove(user.subject(jwt), id);
    }
}
