package com.sakkoldal.backend.service;

import com.sakkoldal.backend.model.entity.UserEntity;
import com.sakkoldal.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class FriendService {
    private final UserRepository users;

    public List<String> list(String subject) {
        return users.findByKeycloakSub(subject)
                .map(user -> user.getFriends().stream().map(UserEntity::getUsername).sorted().toList())
                .orElse(List.of());
    }

    private UserEntity owner(String subject) {
        return users.findByKeycloakSub(subject)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public void add(String subject, String username) {
        var user = owner(subject);
        var friend = users.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (user.getId().equals(friend.getId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        user.getFriends().add(friend);
    }

    public void remove(String subject, String username) {
        owner(subject).getFriends().removeIf(friend -> friend.getUsername().equals(username));
    }
}
