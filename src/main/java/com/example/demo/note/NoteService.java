package com.example.demo.note;

import com.example.demo.note.dto.NoteDto;
import com.example.demo.note.dto.NoteResponse;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<NoteResponse> findAllByOwner(Long ownerId) {
        return noteRepository.findAllByOwnerIdOrderByUpdatedAtDesc(ownerId).stream()
                .map(NoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public NoteResponse findOne(Long id, Long ownerId) {
        return NoteResponse.from(getOwned(id, ownerId));
    }

    @Transactional
    public NoteResponse create(NoteDto dto, Long ownerId) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User no longer exists"));
        Note note = new Note();
        note.setTitle(dto.title());
        note.setContent(dto.content());
        note.setOwner(owner);
        return NoteResponse.from(noteRepository.saveAndFlush(note));
    }

    @Transactional
    public NoteResponse update(Long id, NoteDto dto, Long ownerId) {
        Note note = getOwned(id, ownerId);
        note.setTitle(dto.title());
        note.setContent(dto.content());
        return NoteResponse.from(noteRepository.saveAndFlush(note));
    }

    @Transactional
    public void remove(Long id, Long ownerId) {
        noteRepository.delete(getOwned(id, ownerId));
    }

    /** Returns 404 (not 403) for notes owned by someone else, so note IDs are not leaked. */
    private Note getOwned(Long id, Long ownerId) {
        return noteRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
    }
}

