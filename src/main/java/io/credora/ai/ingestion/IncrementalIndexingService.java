package io.credora.ai.ingestion;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class IncrementalIndexingService {

    private final DocumentIndexRepository repository;
    private final VectorStore vectorStore;

    @Transactional
    public IndexingResult syncSource(
            String source,
            List<Document> documents
    ) {
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("Source is required");
        }

        if (documents == null || documents.isEmpty()) {
            throw new IllegalArgumentException(
                    "Cannot synchronize an empty source"
            );
        }

        var existingHashes = repository.findHashesBySource(source);

        var incomingIds = new HashSet<String>();
        var changedDocuments = new ArrayList<Document>();

        int inserted = 0;
        int updated = 0;
        int skipped = 0;

        for (Document document : documents) {

            String id = document.getId();

            if (!incomingIds.add(id)) {
                throw new IllegalArgumentException(
                        "Duplicate document ID: " + id
                );
            }

            if (!source.equals(document.getMetadata().get("source"))) {
                throw new IllegalArgumentException(
                        "Document source mismatch"
                );
            }

            String newHash =
                    (String) document.getMetadata().get("content_hash");

            if (newHash == null || newHash.isBlank()) {
                throw new IllegalArgumentException(
                        "Missing content hash: " + id
                );
            }

            if (!existingHashes.containsKey(id)) {
                changedDocuments.add(document);
                inserted++;
            } else if (!newHash.equals(existingHashes.get(id))) {
                changedDocuments.add(document);
                updated++;
            } else {
                skipped++;
            }
        }

        var staleIds = new HashSet<>(existingHashes.keySet());

        staleIds.removeAll(incomingIds);

        if (!changedDocuments.isEmpty()) {
            vectorStore.add(changedDocuments);
        }

        if (!staleIds.isEmpty()) {
            vectorStore.delete(List.copyOf(staleIds));
        }

        var result = new IndexingResult(
                documents.size(),
                inserted,
                updated,
                skipped,
                staleIds.size()
        );

        log.info("Indexing result: {}", result);

        return result;
    }
}