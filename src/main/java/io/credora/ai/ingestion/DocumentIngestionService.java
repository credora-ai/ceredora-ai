package io.credora.ai.ingestion;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentReader;
import org.springframework.ai.document.DocumentTransformer;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentIngestionService {

    private final VectorStore vectorStore;

    public void ingest(
            DocumentReader reader,
            DocumentTransformer transformer
    ) {

        // Extract
        List<Document> documents = reader.read();

        log.info("Extracted {} documents", documents.size());

        // Transform
        List<Document> chunks = transformer.apply(documents);

        log.info("Generated {} chunks", chunks.size());

        // Load
        vectorStore.add(chunks);

        log.info("Stored {} chunks in vector store", chunks.size());
    }
}