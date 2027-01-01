package com.sakkoldal.backend.service;

import com.sakkoldal.backend.model.dto.GameFilter;
import com.sakkoldal.backend.model.dto.GamePage;
import com.sakkoldal.backend.repository.FavouriteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FavouriteService {
    private final FavouriteRepository repository;
    private final GameHistoryService history;

    public GamePage list(String subject, GameFilter filter) {
        return history.list(subject, filter, true);
    }

    public void add(String subject, long game) {
        try {
            repository.add(history.owner(subject, game), game);
        } catch (DuplicateKeyException ignored) {
            // Repeated POST requests keep the original favourite.
        }
    }

    public void remove(String subject, long game) {
        repository.remove(history.owner(subject, game), game);
    }
}
