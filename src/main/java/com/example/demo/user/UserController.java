package com.example.demo.user;

import com.example.demo.note.NoteService;
import com.example.demo.note.dto.NoteResponse;
import com.example.demo.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Admin-only user management (like a controller guarded with @Roles('admin')). */
@RestController
@RequestMapping("/users")
@Tag(name = "Admin - Users", description = "Requires ADMIN role")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final NoteService noteService;

    @GetMapping
    public List<UserResponse> findAll() {
        return userService.findAll();
    }

    @GetMapping("/{id}")
    public UserResponse findOne(@PathVariable Long id) {
        return userService.findOne(id);
    }

    @GetMapping("/{id}/notes")
    public List<NoteResponse> findNotesOfUser(@PathVariable Long id) {
        userService.getById(id);
        return noteService.findAllByOwner(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        userService.remove(id, Long.valueOf(jwt.getSubject()));
    }
}
