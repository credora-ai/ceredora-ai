package io.credora.ai.ingestion;

import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentTransformer;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class DeterministicIdTransformer
        implements DocumentTransformer {

    @Override
    public List<Document> apply(List<Document> documents) {

        return documents.stream()
                .map(this::assignId)
                .toList();
    }

    private Document assignId(Document document) {

        Map<String, Object> metadata = document.getMetadata();

        String source = required(metadata, "source");
        String section = required(metadata, "section");
        String chunkIndex = required(metadata, "chunk_index");

        String key = String.join(
                "|",
                source,
                section,
                chunkIndex
        );

        String id = UUID.nameUUIDFromBytes(
                key.getBytes(StandardCharsets.UTF_8)
        ).toString();

        return Document.builder()
                .id(id)
                .text(document.getText())
                .metadata(metadata)
                .build();
    }

    private String required(
            Map<String, Object> metadata,
            String key
    ) {
        Object value = metadata.get(key);

        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException(
                    "Missing metadata: " + key
            );
        }

        return value.toString();
    }
}