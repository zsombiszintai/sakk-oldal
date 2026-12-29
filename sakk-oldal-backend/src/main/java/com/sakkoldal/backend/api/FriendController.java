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
@RequestMapping("/api/friends")
public class FriendController {
    private final FriendService friends;
    private final CurrentUser currentUser;

    @GetMapping
    public List<String> listFriends(@AuthenticationPrincipal Jwt jwt) {
        return friends.list(currentUser.subject(jwt));
    }

    @PutMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addFriend(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        friends.add(currentUser.subject(jwt), username);
    }

    @DeleteMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        friends.remove(currentUser.subject(jwt), username);
    }
}
