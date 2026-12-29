package com.sakkoldal.backend.api;

import com.sakkoldal.backend.model.dto.GameCommand;
import com.sakkoldal.backend.service.GameService;
import com.sakkoldal.backend.service.FriendService;
import java.util.List;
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

    private final FriendService friends;

    public GameController(GameService games, FriendService friends,
                          @Value("${SAKK_CLIENT_ID:sakk-frontend}") String clientId) {
        this.friends = friends;
        this.games = games;
        this.clientId = clientId;
    }

    private String subject(Jwt jwt) {
        if (jwt.getSubject() == null || !clientId.equals(jwt.getClaimAsString("azp"))
                || !"Bearer".equals(jwt.getClaimAsString("typ")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return jwt.getSubject();
    }

    @GetMapping("/api/games/{id}/replay")
    public GameService.Replay replay(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return games.replay(subject(jwt), id);
    }

    @GetMapping("/api/friends")
    public List<String> listFriends(@AuthenticationPrincipal Jwt jwt) {
        return friends.list(subject(jwt));
    }

    @PutMapping("/api/friends/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addFriend(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        friends.add(subject(jwt), username);
    }

    @DeleteMapping("/api/friends/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        friends.remove(subject(jwt), username);
    }

    @PostMapping("/api/game")
    public Map<String,Object> play(@AuthenticationPrincipal Jwt jwt, @RequestBody GameCommand cmd) {
        return games.play(subject(jwt), Objects.toString(jwt.getClaimAsString("preferred_username"), jwt.getSubject()), cmd);
    }
}
