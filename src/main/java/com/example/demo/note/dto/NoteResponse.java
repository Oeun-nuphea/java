package com.example.demo.note.dto;

import com.example.demo.note.Note;

import java.time.Instant;

public record NoteResponse(
        Long id,
        String title,
        String content,
        Long ownerId,
        Instant createdAt,
        Instant updatedAt
) {
    public static NoteResponse from(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getContent(),
                note.getOwner().getId(),
                note.getCreatedAt(),
                note.getUpdatedAt());
    }
}

