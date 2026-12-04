package com.example.demo.note;

import com.example.demo.note.dto.NoteDto;
import com.example.demo.note.dto.NoteResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Notes of the currently logged-in user. */
@RestController
@RequestMapping("/notes")
@Tag(name = "Notes", description = "Notes of the logged-in user")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;

    @GetMapping
    public List<NoteResponse> findAll(@AuthenticationPrincipal Jwt jwt) {
        return noteService.findAllByOwner(userId(jwt));
    }

    @GetMapping("/{id}")
    public NoteResponse findOne(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return noteService.findOne(id, userId(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse create(@Valid @RequestBody NoteDto dto, @AuthenticationPrincipal Jwt jwt) {
        return noteService.create(dto, userId(jwt));
    }

    @PutMapping("/{id}")
    public NoteResponse update(@PathVariable Long id, @Valid @RequestBody NoteDto dto, @AuthenticationPrincipal Jwt jwt) {
        return noteService.update(id, dto, userId(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        noteService.remove(id, userId(jwt));
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}

