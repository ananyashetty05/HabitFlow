package com.habitflow.controller;

import com.habitflow.entity.Note;
import com.habitflow.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;

    @PostMapping
    public ResponseEntity<Note> create(Principal principal, @RequestBody Note note) {
        return ResponseEntity.ok(noteService.createNote(principal.getName(), note));
    }

    @GetMapping
    public ResponseEntity<List<Note>> list(Principal principal) {
        return ResponseEntity.ok(noteService.getNotes(principal.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Note> update(Principal principal, @PathVariable Long id, @RequestBody Note note) {
        return ResponseEntity.ok(noteService.updateNote(principal.getName(), id, note));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(Principal principal, @PathVariable Long id) {
        noteService.deleteNote(principal.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
