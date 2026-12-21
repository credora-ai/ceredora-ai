package io.credora.ai.ingestion;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class DocumentIndexRepository {

    private final JdbcTemplate jdbcTemplate;

    public Map<String, String> findHashesBySource(String source) {

        String sql = """
                SELECT
                    id,
                    metadata ->> 'content_hash' AS content_hash
                FROM public.vector_store
                WHERE metadata ->> 'source' = ?
                """;

        return jdbcTemplate.query(sql, rs -> {

            Map<String, String> hashes = new HashMap<>();

            while (rs.next()) {
                hashes.put(
                        rs.getString("id"),
                        rs.getString("content_hash")
                );
            }

            return hashes;

        }, source);
    }
}