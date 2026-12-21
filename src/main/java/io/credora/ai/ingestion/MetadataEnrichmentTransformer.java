package io.credora.ai.ingestion;

import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentTransformer;

import java.util.HashMap;
import java.util.List;

public record MetadataEnrichmentTransformer(
        String documentTitle,
        String version,
        String category,
        String language
) implements DocumentTransformer {

    @Override
    public List<Document> apply(List<Document> documents) {

        return documents.stream()
                .map(this::enrich)
                .toList();
    }

    private Document enrich(Document document) {

        var metadata = new HashMap<>(document.getMetadata());

        metadata.put("document_title", documentTitle);
        metadata.put("version", version);
        metadata.put("category", category);
        metadata.put("language", language);

        if (metadata.containsKey("title")) {
            metadata.put("section", metadata.get("title"));
        }

        return Document.builder()
                .id(document.getId())
                .text(document.getText())
                .metadata(metadata)
                .build();
    }
}