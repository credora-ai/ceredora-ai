package io.credora.ai;

import io.credora.ai.ingestion.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DocumentIngestionTest {

    @Autowired
    private DocumentIngestionService ingestionService;

    @Autowired
    private TextCleaningTransformer cleaningTransformer;

    @Autowired
    private DeterministicIdTransformer idTransformer;

    @Autowired
    private ContentHashTransformer hashTransformer;

    @Autowired
    private IncrementalIndexingService indexingService;

    @Autowired
    private DocumentIndexRepository documentIndexRepository;

    @Test
    void readMarkdown() {

        var reader = createReader();

        List<Document> documents = reader.read();

        assertFalse(documents.isEmpty());

        System.out.println("Documents: " + documents.size());

        for (Document document : documents) {

            System.out.println("====================");
            System.out.println("ID: " + document.getId());
            System.out.println("Text: " + document.getText());
            System.out.println("Metadata: "
                    + document.getMetadata());
        }
    }

    @Test
    void ingestMarkdown() {

        ingestionService.ingest(
                createReader(),
                cleaningTransformer
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "loan-policy.pdf",
            "wallet-policy.docx",
            "payment-policy.html"
    })
    void readWithTika(String filename) {

        var resource = new ClassPathResource(
                "documents/" + filename
        );

        var reader = new TikaDocumentReader(resource);

        List<Document> documents = reader.read();

        assertFalse(documents.isEmpty());

        System.out.println("File: " + filename);
        System.out.println("Documents: " + documents.size());

        for (Document document : documents) {

            System.out.println("====================");
            System.out.println("ID: " + document.getId());
            System.out.println("Metadata: "
                    + document.getMetadata());

            String text = document.getText();

            if (text != null) {
                System.out.println("Characters: " + text.length());
                System.out.println("Text: " + text.substring(
                        0, Math.min(500, text.length())
                ));
            }
        }
    }

    @Test
    void tokenBasedChunking() {

        var resource = new ClassPathResource(
                "documents/loan-policy.pdf"
        );

        var reader = new TikaDocumentReader(resource);

        List<Document> documents = reader.read();

        List<Document> cleanedDocuments =
                cleaningTransformer.apply(documents);

        var splitter = TokenTextSplitter.builder()
                .withChunkSize(300)
                .withChunkOverlap(50)
                .withMinChunkSizeChars(100)
                .withMinChunkLengthToEmbed(5)
                .withKeepSeparator(true)
                .build();

        List<Document> chunks = splitter.apply(cleanedDocuments);

        System.out.println("Documents: " + documents.size());
        System.out.println("Chunks: " + chunks.size());

        for (int i = 0; i < chunks.size(); i++) {

            Document chunk = chunks.get(i);

            System.out.println("==========================");
            System.out.println("Chunk: " + (i + 1));
            System.out.println("ID: " + chunk.getId());
            System.out.println("Metadata: " + chunk.getMetadata());
            System.out.println("Characters: " + chunk.getText().length());
            System.out.println("Content:");
            System.out.println(chunk.getText());
        }
    }

    @Test
    void metadataEnrichment() {

        var reader = createReader();

        var documents = reader.read();

        var cleanedDocuments =
                cleaningTransformer.apply(documents);

        var metadataTransformer =
                new MetadataEnrichmentTransformer(
                        "Credora Credit Policy",
                        "1.0",
                        "CREDIT",
                        "en"
                );

        var enrichedDocuments =
                metadataTransformer.apply(cleanedDocuments);

        var splitter = TokenTextSplitter.builder()
                .withChunkSize(300)
                .withChunkOverlap(50)
                .build();

        var chunks = splitter.apply(enrichedDocuments);

        for (Document chunk : chunks) {

            System.out.println("====================");
            System.out.println(chunk.getText());
            System.out.println(chunk.getMetadata());
        }
    }

    @Test
    void deterministicIdTest() {

        var firstRun = prepareDocuments();
        var secondRun = prepareDocuments();

        var firstIds = firstRun.stream()
                .map(Document::getId)
                .toList();

        var secondIds = secondRun.stream()
                .map(Document::getId)
                .toList();

        System.out.println("First run: " + firstIds);
        System.out.println("Second run: " + secondIds);

        assertEquals(firstIds, secondIds);

        assertEquals(
                firstIds.size(),
                firstIds.stream().distinct().count()
        );
    }

    @Test
    void contentHashTest() {

        var firstRun = prepareDocuments();
        var secondRun = prepareDocuments();

        var original = firstRun.getFirst();
        var repeated = secondRun.getFirst();

        var modified = Document.builder()
                .id(original.getId())
                .text(original.getText().replace(
                        "18 years", "21 years"
                ))
                .metadata(original.getMetadata())
                .build();

        var updated = hashTransformer
                .apply(List.of(modified))
                .getFirst();

        System.out.println("Original ID: " + original.getId());
        System.out.println("Updated ID: " + updated.getId());

        System.out.println("Original Hash: "
                + original.getMetadata().get("content_hash"));

        System.out.println("Repeated Hash: "
                + repeated.getMetadata().get("content_hash"));

        System.out.println("Updated Hash: "
                + updated.getMetadata().get("content_hash"));

        assertEquals(original.getId(), updated.getId());

        assertEquals(
                original.getMetadata().get("content_hash"),
                repeated.getMetadata().get("content_hash")
        );

        assertNotEquals(
                original.getMetadata().get("content_hash"),
                updated.getMetadata().get("content_hash")
        );
    }

    @Test
    @Transactional
    void incrementalIndexingTest() {

        String source = "credit-policy.md";

        var documents = prepareDocuments();

        // First ingestion
        var first = indexingService.syncSource(source, documents);

        System.out.println("First: " + first);

        // Repeated ingestion
        var second = indexingService.syncSource(
                source,
                prepareDocuments()
        );

        System.out.println("Second: " + second);

        assertEquals(5, second.skipped());
        assertEquals(0, second.inserted());
        assertEquals(0, second.updated());

        // Modify one chunk
        var modifiedDocuments = new ArrayList<>(documents);

        var original = documents.getFirst();

        var modified = Document.builder()
                .id(original.getId())
                .text(original.getText().replace(
                        "18 years", "21 years"
                ))
                .metadata(original.getMetadata())
                .build();

        modifiedDocuments.set(0, modified);

        var rehashed = hashTransformer.apply(modifiedDocuments);

        // Changed ingestion
        var third = indexingService.syncSource(source, rehashed);

        System.out.println("Third: " + third);

        assertEquals(1, third.updated());
        assertEquals(4, third.skipped());
        assertEquals(0, third.inserted());

        var fourth = indexingService.syncSource(source, rehashed);

        assertEquals(5, fourth.skipped());
    }

    @Test
    @Transactional
    void staleChunkRemovalTest() {

        String source = "credit-policy.md";

        var documents = prepareDocuments();

        var first = indexingService.syncSource(source, documents);

        System.out.println("First: " + first);

        var modifiedDocuments = new ArrayList<>(documents);

        var removedDocument = modifiedDocuments.removeFirst();

        var second = indexingService.syncSource(
                source,
                modifiedDocuments
        );

        System.out.println("Second: " + second);

        var stored = documentIndexRepository.findHashesBySource(source);

        assertEquals(1, second.deleted());
        assertEquals(4, second.skipped());
        assertEquals(4, stored.size());
        assertFalse(stored.containsKey(removedDocument.getId()));

        var third = indexingService.syncSource(source, documents);

        System.out.println("Third: " + third);

        assertEquals(1, third.inserted());
        assertEquals(4, third.skipped());
        assertEquals(0, third.deleted());

        assertEquals(
                5,
                documentIndexRepository.findHashesBySource(source).size()
        );
    }

    private List<Document> prepareDocuments() {

        var documents = createReader().read();

        var cleaned = cleaningTransformer.apply(documents);

        var enriched = new MetadataEnrichmentTransformer(
                "Credora Credit Policy",
                "1.0",
                "CREDIT",
                "en"
        ).apply(cleaned);

        var chunks = TokenTextSplitter.builder()
                .withChunkSize(300)
                .withChunkOverlap(50)
                .build()
                .apply(enriched);

        var identified = idTransformer.apply(chunks);

        return hashTransformer.apply(identified);
    }

    private MarkdownDocumentReader createReader() {

        var resource = new ClassPathResource(
                "documents/credit-policy.md"
        );

        var config = MarkdownDocumentReaderConfig.builder()
                .withHorizontalRuleCreateDocument(true)
                .withIncludeCodeBlock(false)
                .withIncludeBlockquote(false)
                .withAdditionalMetadata(
                        "source", "credit-policy.md"
                )
                .withAdditionalMetadata(
                        "category", "CREDIT"
                )
                .build();

        return new MarkdownDocumentReader(resource, config);
    }
}