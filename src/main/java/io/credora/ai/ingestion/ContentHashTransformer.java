package io.credora.ai.ingestion;

import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentTransformer;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;

@Component
public class ContentHashTransformer
        implements DocumentTransformer {

    @Override
    public List<Document> apply(List<Document> documents) {

        return documents.stream()
                .map(this::addContentHash)
                .toList();
    }

    private Document addContentHash(Document document) {

        var metadata = new HashMap<>(document.getMetadata());

        metadata.put(
                "content_hash",
                calculateHash(document.getText())
        );

        return Document.builder()
                .id(document.getId())
                .text(document.getText())
                .metadata(metadata)
                .build();
    }

    private String calculateHash(String text) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    text.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable", e
            );
        }
    }
}