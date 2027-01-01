package com.sakkoldal.backend.service;

import com.sakkoldal.backend.model.dto.Note;
import com.sakkoldal.backend.repository.NoteRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
public class NoteService {
    private final NoteRepository repository;
    private final GameHistoryService history;

    public List<Note> notes(String subject, long game) {
        return repository.notes(history.owner(subject, game),game);
    }

    private String validated(String body) {
        if (body == null || body.isBlank() || body.length() > 1000)
            throw new ResponseStatusException(BAD_REQUEST);
        return body.strip();
    }

    public void add(String subject, long game, Integer ply, String body) {
        try {
            repository.insert(history.owner(subject, game),game,ply,validated(body));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(BAD_REQUEST,"Invalid move",ex);
        }
    }

    public void edit(String subject, long id, String body) {
        if (repository.edit(subject, id, validated(body)) == 0)
            throw new ResponseStatusException(NOT_FOUND);
    }

    public void delete(String subject, long id) {
        if (repository.delete(subject, id) == 0)
            throw new ResponseStatusException(NOT_FOUND);
    }
}
