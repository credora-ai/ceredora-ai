package io.credora.ai.service;

import io.credora.ai.dto.ConversationMessageResponse;
import io.credora.ai.dto.ConversationResponse;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.Session;
import org.springframework.ai.session.SessionAttributes;
import org.springframework.ai.session.SessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ConversationService {

    private final SessionService sessions;
    private final SessionRepository repository;

    public ConversationService(
            SessionService sessions,
            SessionRepository repository
    ) {
        this.sessions = sessions;
        this.repository = repository;
    }

    private static String prefix(String subject) {

        if (!StringUtils.hasText(subject)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED
            );
        }

        return subject + ":";
    }

    private boolean visible(
            Session session,
            String subject
    ) {

        return session != null

                && subject.equals(
                session.metadata().get(
                        SessionAttributes.PRINCIPAL_NAME
                )
        )

                && (
                session.expiresAt() == null
                        || session.expiresAt().isAfter(Instant.now())
        );
    }

    private Session owned(
            String subject,
            UUID id
    ) {

        Session session = sessions.findById(
                prefix(subject) + id
        );

        if (!visible(session, subject)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND
            );
        }

        return session;
    }

    private ConversationResponse summary(
            Session session,
            UUID id
    ) {

        Object value = session.metadata().get("title");

        String title = value instanceof String s
                && !s.isBlank()
                ? s
                : "New conversation";

        return new ConversationResponse(
                id,
                title,
                session.createdAt()
        );
    }

    public List<ConversationResponse> findAll(
            String subject
    ) {

        String prefix = prefix(subject);

        var result = new ArrayList<ConversationResponse>();

        var userSessions = sessions.findByMetadata(
                SessionAttributes.PRINCIPAL_NAME,
                subject
        );

        for (var session : userSessions) {

            if (!visible(session, subject)
                    || !session.id().startsWith(prefix)) {
                continue;
            }

            String suffix = session.id()
                    .substring(prefix.length());

            try {

                UUID id = UUID.fromString(suffix);

                if (id.toString().equals(suffix)) {
                    result.add(summary(session, id));
                }

            } catch (IllegalArgumentException ignored) {
                // Older sessions may have non-UUID identifiers.
            }
        }

        result.sort(
                Comparator.comparing(
                        ConversationResponse::createdAt
                ).reversed()
        );

        return result;
    }

    public List<ConversationMessageResponse> getMessages(
            String subject,
            UUID id
    ) {

        Session session = owned(subject, id);

        return sessions.getEvents(
                        session.id(),
                        EventFilter.all()
                )
                .stream()

                .filter(event ->
                        event.hasMessage()
                                && !event.isSynthetic()
                                && !event.hasToolCalls()
                )

                .filter(event ->
                        event.getMessageType() == MessageType.USER
                                || event.getMessageType() == MessageType.ASSISTANT
                )

                .filter(event ->
                        StringUtils.hasText(
                                event.getMessage().getText()
                        )
                )

                .map(event ->
                        new ConversationMessageResponse(
                                event.getId(),

                                event.getMessageType()
                                        .name()
                                        .toLowerCase(Locale.ROOT),

                                event.getMessage().getText(),

                                event.getTimestamp()
                        )
                )

                .toList();
    }

    @Transactional
    public ConversationResponse rename(
            String subject,
            UUID id,
            String title
    ) {

        Session old = owned(subject, id);

        var metadata = new HashMap<>(old.metadata());

        metadata.put("title", title.strip());

        Session updated = Session.builder()
                .id(old.id())
                .createdAt(old.createdAt())
                .expiresAt(old.expiresAt())
                .metadata(metadata)
                .build();

        return summary(
                repository.save(updated),
                id
        );
    }

    @Transactional
    public void delete(
            String subject,
            UUID id
    ) {

        sessions.delete(
                owned(subject, id).id()
        );
    }
}