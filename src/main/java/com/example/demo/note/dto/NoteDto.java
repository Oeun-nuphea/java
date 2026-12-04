package com.example.demo.note.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for creating and updating a note. */
public record NoteDto(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10000) String content
) {
}

