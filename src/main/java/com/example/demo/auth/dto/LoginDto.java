package com.example.demo.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginDto(

        @Schema(
            description = "User email address",
            example = "admin@example.com"
        )
        @NotBlank
        @Email
        String email,

        @Schema(
            description = "User password",
            example = "admin12345"
        )
        @NotBlank
        String password
) {
}