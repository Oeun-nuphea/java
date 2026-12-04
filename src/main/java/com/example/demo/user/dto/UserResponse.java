package com.example.demo.user.dto;

import com.example.demo.user.Role;
import com.example.demo.user.User;

import java.time.Instant;

/** Public view of a user (no password). */
public record UserResponse(
        Long id,
        String name,
        String email,
        Role role,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }
}

