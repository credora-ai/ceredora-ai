package io.credora.ai.controller;

import io.credora.ai.config.ChatSettings;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ModelController {

    private final ChatSettings settings;

    public ModelController(ChatSettings settings) {
        this.settings = settings;
    }

    @GetMapping("/api/v1/models")
    @PreAuthorize("hasAuthority('SCOPE_ai:chat')")
    public ResponseEntity<List<ChatSettings.Model>> models() {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(settings.models());
    }
}