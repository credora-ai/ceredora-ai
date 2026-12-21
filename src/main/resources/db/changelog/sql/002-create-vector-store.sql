--liquibase formatted sql

--changeset mehdi:enable-pgvector
CREATE EXTENSION IF NOT EXISTS vector;

--changeset mehdi:create-vector-store
CREATE TABLE public.vector_store
(
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content   TEXT NOT NULL,
    metadata  JSONB,
    embedding VECTOR(768) NOT NULL
);

--changeset mehdi:create-vector-store-hnsw-index
CREATE INDEX idx_vector_store_embedding_hnsw
    ON public.vector_store
        USING hnsw (embedding vector_ip_ops);