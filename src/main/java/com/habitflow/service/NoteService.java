package com.habitflow.service;

import com.habitflow.entity.Note;
import com.habitflow.entity.User;
import com.habitflow.repository.NoteRepository;
import com.habitflow.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NoteService {
    @Autowired private NoteRepository noteRepository;
    @Autowired private UserRepository userRepository;

    public Note createNote(String email, Note note) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        note.setUser(user);
        return noteRepository.save(note);
    }

    public List<Note> getNotes(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return noteRepository.findByUserId(user.getId());
    }

    public Note updateNote(String email, Long id, Note update) {
        Note note = noteRepository.findById(id).orElseThrow();
        validateOwnership(email, note.getUser());
        note.setContent(update.getContent());
        return noteRepository.save(note);
    }

    public void deleteNote(String email, Long id) {
        Note note = noteRepository.findById(id).orElseThrow();
        validateOwnership(email, note.getUser());
        noteRepository.deleteById(id);
    }

    private void validateOwnership(String email, User user) {
        if (user == null || !user.getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify this note");
        }
    }
}
