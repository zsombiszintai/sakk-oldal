package com.sakkoldal.backend.api;

import com.sakkoldal.backend.model.dto.NewNote;
import com.sakkoldal.backend.model.dto.Note;
import com.sakkoldal.backend.model.dto.UpdateNote;
import com.sakkoldal.backend.service.NoteService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {
    private final NoteService service;
    private final CurrentUser user;

    @GetMapping
    public List<Note> notes(@AuthenticationPrincipal Jwt jwt, @RequestParam long gameId) {
        return service.notes(user.subject(jwt), gameId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@AuthenticationPrincipal Jwt jwt, @RequestParam long gameId, @RequestBody NewNote note) {
        service.add(user.subject(jwt), gameId, note.ply(), note.body());
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @RequestBody UpdateNote note) {
        service.edit(user.subject(jwt), id, note.body());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.delete(user.subject(jwt), id);
    }
}
