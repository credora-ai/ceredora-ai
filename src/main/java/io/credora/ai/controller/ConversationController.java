package io.credora.ai.controller;

import io.credora.ai.dto.ConversationResponse;
import io.credora.ai.dto.ConversationMessageResponse;
import io.credora.ai.dto.RenameConversationRequest;
import io.credora.ai.service.ConversationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/conversations")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('SCOPE_ai:chat')")
public class ConversationController {

    private final ConversationService conversationService;

    @GetMapping
    public List<ConversationResponse> findAll(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return conversationService.findAll(jwt.getSubject());
    }

    @GetMapping("/{id}/messages")
    public List<ConversationMessageResponse> getMessages(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return conversationService.getMessages(
                jwt.getSubject(), id
        );
    }

    @PatchMapping("/{id}")
    public ConversationResponse rename(
            @PathVariable UUID id,
            @Valid @RequestBody RenameConversationRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {

        return conversationService.rename(
                jwt.getSubject(),
                id,
                request.title()
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {

        conversationService.delete(
                jwt.getSubject(),
                id
        );
    }
}