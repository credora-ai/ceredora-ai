package io.credora.ai.service;

import io.credora.ai.config.ChatSettings;
import io.credora.ai.dto.ChatRequest;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.session.SessionAttributes;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.advisor.SessionMemoryAdvisor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.util.Map;

@Service
public class ChatService {
    private final ChatClient chat;
    private final ChatSettings settings;
    private final McpTools mcp;

    public ChatService(@Qualifier("memoryChatClient") ChatClient chat,
                       ChatSettings settings, McpTools mcp) {
        this.chat = chat;
        this.settings = settings;
        this.mcp = mcp;
    }

    public Flux<String> stream(ChatRequest input, Jwt jwt) {
        if (!settings.accepts(input.model())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported model");
        }
        String subject = jwt.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing subject");
        }
        String sid = subject + ":" + input.conversationId();
        String text = input.message().strip().replaceAll("\\s+", " ");
        String title = text.substring(0, text.offsetByCodePoints(0,
                Math.min(60, text.codePointCount(0, text.length()))));
        Map<String, Object> metadata = Map.of(
                SessionAttributes.PRINCIPAL_NAME, subject, "title", title);
        var options = OllamaChatOptions.builder()
                .model(input.model());
        return mcp.withTools(jwt.getTokenValue(), tools -> chat.prompt()
                .options(options)
                .advisors(SessionAdvisors.session(sid))
                .advisors(a -> a.param(SessionMemoryAdvisor.SESSION_METADATA_CONTEXT_KEY, metadata))
                .user(input.message())
                .tools(tools)
                .stream().content());
    }
}
