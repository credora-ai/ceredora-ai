package io.credora.ai;

import io.credora.ai.service.ConversationService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.session.Session;
import org.springframework.ai.session.SessionAttributes;
import org.springframework.ai.session.SessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConversationServiceTest {

    private final SessionService sessions =
            mock(SessionService.class);

    private final SessionRepository repo =
            mock(SessionRepository.class);

    private final ConversationService service =
            new ConversationService(sessions, repo);

    private final UUID id = UUID.randomUUID();

    private Session session(String owner) {

        return Session.builder()
                .id("alice:" + id)
                .createdAt(Instant.now())
                .expiresAt(
                        Instant.now().plusSeconds(3600)
                )
                .metadata(
                        Map.of(
                                SessionAttributes.PRINCIPAL_NAME,
                                owner,
                                "title",
                                "Old"
                        )
                )
                .build();
    }

    @Test
    void refusesWrongOwner() {

        when(sessions.findById("alice:" + id))
                .thenReturn(session("bob"));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.delete("alice", id)
        );

        assertEquals(
                404,
                error.getStatusCode().value()
        );

        verify(sessions, never())
                .delete(anyString());
    }

    @Test
    void renamePreservesMetadataAndExpiry() {

        var old = session("alice");

        when(sessions.findById(old.id()))
                .thenReturn(old);

        when(repo.save(any(Session.class)))
                .thenAnswer(call -> {

                    Session saved = call.getArgument(0);

                    assertEquals(
                            old.expiresAt(),
                            saved.expiresAt()
                    );

                    assertEquals(
                            "alice",
                            saved.metadata().get(
                                    SessionAttributes.PRINCIPAL_NAME
                            )
                    );

                    return saved;
                });

        assertEquals(
                "New",
                service.rename(
                        "alice",
                        id,
                        " New "
                ).title()
        );
    }
}