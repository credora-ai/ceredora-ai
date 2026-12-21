package io.credora.ai.ingestion;

public record IndexingResult(
        int total,
        int inserted,
        int updated,
        int skipped,
        int deleted
) {
}