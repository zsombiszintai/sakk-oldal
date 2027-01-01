package com.sakkoldal.backend.api;

import com.sakkoldal.backend.model.dto.PendingRequest;
import com.sakkoldal.backend.service.FriendRequestService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/friendrequest")
public class FriendRequestController {
    private final FriendRequestService requests;
    private final CurrentUser currentUser;

    @GetMapping
    public List<PendingRequest> pending(@AuthenticationPrincipal Jwt jwt) {
        return requests.pending(currentUser.subject(jwt));
    }

    @PostMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
        requests.send(currentUser.subject(jwt), username);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resolve(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @RequestBody boolean accept) {
        requests.resolve(currentUser.subject(jwt), id, accept);
    }
}
