package io.credora.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ChatRequest(

        @NotNull
        UUID conversationId,

        @NotBlank
        @Size(max = 8000)
        String message,

        @NotBlank
        @Size(max = 128)
        String model

) {
}