package io.credora.ai.dto;

import java.time.Instant;

public record ConversationMessageResponse(
        String id,
        String role,
        String content,
        Instant timestamp
) {
}