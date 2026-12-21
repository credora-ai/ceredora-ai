package io.credora.ai.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties("credora.chat")
@Validated
public record ChatSettings(
        @NotBlank String language,
        @NotNull Resource systemPrompt,
        @NotEmpty List<@Valid Model> models,
        @NotBlank String mcpBaseUrl,
        @NotBlank String mcpEndpoint,
        @NotNull Duration mcpTimeout) {
    public record Model(@NotBlank String id, @NotBlank String label) {}
    public boolean accepts(String id) {
        return models.stream().anyMatch(m -> m.id().equals(id));
    }
}
