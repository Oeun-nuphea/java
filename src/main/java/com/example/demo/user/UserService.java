package com.example.demo.user;

import com.example.demo.note.NoteRepository;
import com.example.demo.user.dto.CreateUserDto;
import com.example.demo.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final NoteRepository noteRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findOne(Long id) {
        return UserResponse.from(getById(id));
    }

    /** Creates a normal USER account (used by registration). */
    @Transactional
    public User create(CreateUserDto dto) {
        return create(dto, Role.USER);
    }

    @Transactional
    public User create(CreateUserDto dto, Role role) {
        if (userRepository.existsByEmail(dto.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }
        User user = new User();
        user.setName(dto.name());
        user.setEmail(dto.email());
        user.setPassword(passwordEncoder.encode(dto.password()));
        user.setRole(role);
        return userRepository.save(user);
    }

    /** Deletes a user and all of their notes. Admins cannot delete themselves. */
    @Transactional
    public void remove(Long id, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot delete your own account");
        }
        User user = getById(id);
        noteRepository.deleteAllByOwnerId(user.getId());
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
