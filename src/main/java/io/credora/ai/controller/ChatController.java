package io.credora.ai.controller;

import io.credora.ai.dto.ChatDelta;
import io.credora.ai.dto.ChatRequest;
import io.credora.ai.service.ChatService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {
    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private final ChatService chat;
    public ChatController(ChatService chat) { this.chat = chat; }

    @PreAuthorize("hasAuthority('SCOPE_ai:chat') and hasAuthority('SCOPE_mcp:access')")
    @PostMapping(value="/client/memory/stream", produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<ChatDelta>> stream(
            @Valid @RequestBody ChatRequest input, @AuthenticationPrincipal Jwt jwt) {
        return chat.stream(input, jwt)
                .map(chunk -> event("delta", chunk))
                .concatWithValues(event("done", ""))
                .onErrorResume(ex -> {

                    log.error(
                            "Chat streaming failed. conversationId={}",
                            input.conversationId(),
                            ex
                    );

                    return Flux.just(event("error", "CHAT_STREAM_FAILED"));
                });
    }

    private static ServerSentEvent<ChatDelta> event(String type, String value) {
        return ServerSentEvent.builder(new ChatDelta(value)).event(type).build();
    }
}
