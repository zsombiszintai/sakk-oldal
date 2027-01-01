package com.sakkoldal.backend.api;

import com.sakkoldal.backend.service.FriendService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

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

    @DeleteMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        friends.remove(currentUser.subject(jwt), username);
    }
}
