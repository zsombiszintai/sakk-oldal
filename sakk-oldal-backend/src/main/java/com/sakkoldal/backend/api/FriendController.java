package com.sakkoldal.backend.api;

import com.sakkoldal.backend.service.FriendService;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class FriendController {
    private final FriendService friends;
    private final CurrentUser currentUser;

    @GetMapping("/friends")
    public List<String> listFriends(@AuthenticationPrincipal Jwt jwt) {
        return friends.list(currentUser.subject(jwt));
    }

    @GetMapping("/friendrequest")
    public List<FriendService.Pending> pending(@AuthenticationPrincipal Jwt jwt) {
        return friends.pending(currentUser.subject(jwt));
    }

    @PostMapping("/friendrequest/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        friends.send(currentUser.subject(jwt), username);
    }

    @PutMapping("/friendrequest/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resolve(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @RequestBody boolean accept) {
        friends.resolve(currentUser.subject(jwt), id, accept);
    }

    @DeleteMapping("/friends/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        friends.remove(currentUser.subject(jwt), username);
    }
}
