package io.credora.ai.ingestion;

import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentTransformer;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TextCleaningTransformer
        implements DocumentTransformer {

    @Override
    public List<Document> apply(List<Document> documents) {

        return documents.stream()
                .filter(document -> document.getText() != null)
                .map(this::clean)
                .filter(document -> !document.getText().isBlank())
                .toList();
    }

    private Document clean(Document document) {

        String text = document.getText()
                .replace("\r\n", "\n")
                .replaceAll("(?<=[.!?])(?=[A-Z])", " ")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .strip();

        return Document.builder()
                .id(document.getId())
                .text(text)
                .metadata(document.getMetadata())
                .build();
    }
}