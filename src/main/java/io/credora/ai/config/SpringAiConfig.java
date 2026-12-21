package io.credora.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ChatSettings.class)
public class SpringAiConfig {

    @Bean
    ChatClient memoryChatClient(
            ChatClient.Builder builder,
            SessionService sessions,
            ChatSettings settings
    ) throws IOException {

        String system = settings.systemPrompt()
                .getContentAsString(StandardCharsets.UTF_8)
                .replace("{language}", settings.language());

        if (system.isBlank()) {
            throw new IllegalStateException("Empty system.st");
        }

        return builder
                .defaultSystem(system)
                .defaultAdvisors(
                        SessionAdvisors.builder(sessions)
                                .compaction(
                                        new TurnCountTrigger(5),
                                        WindowCompactionStrategy.builder()
                                                .lastTurns(3)
                                                .build()
                                )
                                .build()
                )
                .build();
    }
}