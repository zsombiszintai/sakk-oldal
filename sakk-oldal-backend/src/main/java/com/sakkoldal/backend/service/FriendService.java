package com.sakkoldal.backend.service;

import com.sakkoldal.backend.model.entity.UserEntity;
import com.sakkoldal.backend.repository.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public void remove(String subject, String username) {
        var pair = users.findByKeycloakSubOrUsernameOrderById(subject, username);
        if (pair.size() != 2) return;
        pair.get(0).getFriends().remove(pair.get(1));
        pair.get(1).getFriends().remove(pair.get(0));
    }
}
