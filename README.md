# Credora AI

Credora AI is a conversational financial assistant built with
Java, Spring Boot and Spring AI.

It integrates locally hosted large language models with financial
services through the Model Context Protocol (MCP), providing
authenticated conversations, persistent chat memory, dynamic
model selection and real-time response streaming.

## Project Goals

The project explores practical AI Software Engineering through
a financial services use case.

Its primary objectives are:

- Integrating large language models into Java applications
- Providing authenticated access to financial services
- Managing persistent conversational memory
- Enabling dynamic tool discovery and execution
- Supporting locally hosted language models
- Providing real-time streaming responses
- Establishing a foundation for Retrieval-Augmented Generation

## Architecture

```mermaid
flowchart TD

    UI[Angular Frontend]
    AI[Credora AI]
    LLM[Ollama]
    DB[(PostgreSQL)]
    MCP[MCP Server]
    CORE[Credora Core]
    COREDB[(Financial Database)]

    UI -->|REST and SSE| AI
    AI -->|Chat Completion| LLM
    AI -->|Session Memory| DB
    AI -->|Streamable HTTP| MCP
    MCP -->|Authenticated REST| CORE
    CORE --> COREDB
```

## Related Services

| Service | Responsibility | Default Port |
|---|---|---|
| Credora Frontend | Angular chat interface | 4200 |
| Credora Core | Financial services and authentication | 8080 |
| Credora MCP Server | Financial tool exposure | 8081 |
| Credora AI | AI orchestration and chat | 8082 |
| Ollama | Local language model inference | 11434 |
| PostgreSQL | Persistent session storage | 5432 |

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Application development |
| Spring Boot 4.2.0 | Application framework |
| Spring AI 2.1.0 | AI integration |
| Spring Security | Authentication and authorization |
| OAuth2 Resource Server | JWT validation |
| Ollama | Local model execution |
| PostgreSQL | Conversation persistence |
| Liquibase | Database migrations |
| MCP Java SDK | Remote tool integration |
| Project Reactor | Reactive streaming |
| Server-Sent Events | Real-time response delivery |
| Maven | Dependency management |

## Features

- JWT-based authentication
- Scope-based authorization
- RSA signature verification
- Configurable system prompts
- Dynamic language model selection
- Persistent conversation history
- Conversation renaming and deletion
- Session-based chat memory
- Window-based context compaction
- MCP tool discovery
- MCP tool execution
- Streaming chat responses
- User-specific conversation isolation

## Prerequisites

- JDK 21
- PostgreSQL
- Ollama
- Credora Core
- Credora MCP Server

Docker is optional but recommended for local infrastructure.

## Getting Started

### 1. Configure PostgreSQL

Create a dedicated database.

```sql
CREATE DATABASE credora_ai_dev;
```

The configured database user must have permission to apply
Liquibase migrations.

Liquibase manages the required session tables.

### 2. Configure Ollama

Install the required language models.

```bash
ollama pull qwen3:4b-instruct
ollama pull qwen3:8b
```

For the planned embedding integration:

```bash
ollama pull embeddinggemma-2:270m
```

When Ollama runs inside Docker:

```bash
docker exec -it ollama ollama list
```

Check currently loaded models:

```bash
docker exec -it ollama ollama ps
```

The default Ollama endpoint is:

```text
http://localhost:11434
```

The chat models must support tool calling.

### 3. Configure Authentication

Credora AI validates JWT access tokens issued by Credora Core.

The expected public key location is:

```text
~/.config/credora/public.pem
```

The public key must use X.509 PEM format.

The private signing key must remain in the authentication
service and must never be committed to this repository.

### 4. Configure Environment Variables

| Variable | Default |
|---|---|
| DB_URL | jdbc:postgresql://localhost:5432/credora_ai_dev |
| DB_USERNAME | postgres |
| DB_PASSWORD | Required |
| JWT_PUBLIC_KEY | file:${user.home}/.config/credora/public.pem |
| JWT_ISSUER | credora-core |
| OLLAMA_BASE_URL | http://localhost:11434 |
| CREDORA_MCP_BASE_URL | http://127.0.0.1:8081 |

Example:

```bash
export DB_USERNAME=postgres
export DB_PASSWORD='your-development-password'
export JWT_ISSUER=credora-core
export OLLAMA_BASE_URL=http://localhost:11434
export CREDORA_MCP_BASE_URL=http://127.0.0.1:8081
```

Use dedicated development credentials.

When deploying services in separate containers, replace
localhost addresses with the appropriate service hostnames.

### 5. Build and Run

```bash
./mvnw clean test
```

```bash
./mvnw spring-boot:run
```

The application starts on port 8082.

### 6. Health Check

```bash
curl http://localhost:8082/actuator/health
```

## Model Configuration

Available chat models are configured in:

```text
src/main/resources/application.yml
```

```yaml
credora:
  chat:
    models:
      - id: "qwen3:4b-instruct"
        label: "Qwen3 4B Instruct"

      - id: "qwen3:8b"
        label: "Qwen3 8B"
```

The first entry defines the default model.

Only configured model identifiers are accepted by the chat API.

The frontend retrieves the available models from the backend.

Restart the application after modifying the configuration.

## System Prompt

The financial assistant's behavior is configured through:

```text
src/main/resources/prompts/system.st
```

The template supports the following variable:

| Variable | Description |
|---|---|
| language | Preferred response language |

The system prompt is loaded during application startup.

## Authentication and Authorization

Credora AI acts as an OAuth2 Resource Server.

JWT validation includes:

- RSA signature verification using RS256
- Token expiration
- Expected issuer
- Expected audience

### Required Scopes

| Scope | Purpose |
|---|---|
| ai:chat | Access chat and conversation APIs |
| mcp:access | Access MCP-enabled chat |

Financial operations must also be authorized by the MCP
Server and Credora Core.

## REST API

Base URL:

```text
http://localhost:8082/api/v1
```

### Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /models | List available chat models |
| POST | /chat/client/memory/stream | Stream a chat response |
| GET | /conversations | List conversations |
| GET | /conversations/{id}/messages | Retrieve conversation history |
| PATCH | /conversations/{id} | Rename a conversation |
| DELETE | /conversations/{id} | Delete a conversation |

All endpoints require a valid Bearer token.

### List Models

```bash
curl -sS http://localhost:8082/api/v1/models \
  -H "Authorization: Bearer $TOKEN"
```

Example response:

```json
[
  {
    "id": "qwen3:4b-instruct",
    "label": "Qwen3 4B Instruct"
  },
  {
    "id": "qwen3:8b",
    "label": "Qwen3 8B"
  }
]
```

### Stream a Chat Response

```bash
curl -N -sS \
  http://localhost:8082/api/v1/chat/client/memory/stream \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -H "Accept: text/event-stream, application/json" \
  -d '{
    "conversationId": "ef9b6b19-c53f-45ce-8c4c-f5b471d22c95",
    "message": "What is my current wallet balance?",
    "model": "qwen3:4b-instruct"
  }'
```

### Request Parameters

| Field | Type | Required |
|---|---|---|
| conversationId | UUID | Yes |
| message | String | Yes |
| model | String | Yes |

Generate a new UUID when creating a conversation.

Reuse the same UUID when continuing an existing conversation,
including when switching language models.

### Streaming Protocol

The chat endpoint uses Server-Sent Events.

Example response:

```text
event: delta
data: {"content":"Your"}

event: delta
data: {"content":" wallet"}

event: delta
data: {"content":" balance"}

event: done
data: {"content":""}
```

Supported events:

| Event | Description |
|---|---|
| delta | Incremental response content |
| done | Successful completion |
| error | Stream execution failure |

Clients must preserve whitespace between received chunks.

An error event can occur after an HTTP 200 response has
already started.

Clients must not automatically retry partially completed
chat requests.

### List Conversations

```bash
curl -sS http://localhost:8082/api/v1/conversations \
  -H "Authorization: Bearer $TOKEN"
```

Example response:

```json
[
  {
    "id": "ef9b6b19-c53f-45ce-8c4c-f5b471d22c95",
    "title": "What is my current wallet balance?",
    "createdAt": "2026-12-19T12:00:00Z"
  }
]
```

### Retrieve Conversation Messages

```bash
curl -sS \
  http://localhost:8082/api/v1/conversations/$CONVERSATION_ID/messages \
  -H "Authorization: Bearer $TOKEN"
```

Example response:

```json
[
  {
    "id": "message-id",
    "role": "user",
    "content": "What is my wallet balance?",
    "timestamp": "2026-12-19T12:00:00Z"
  }
]
```

Internal system messages, tool calls, tool results and
synthetic messages are excluded from the frontend response.

### Rename a Conversation

```bash
curl -sS -X PATCH \
  http://localhost:8082/api/v1/conversations/$CONVERSATION_ID \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Wallet information"
  }'
```

### Delete a Conversation

```bash
curl -i -X DELETE \
  http://localhost:8082/api/v1/conversations/$CONVERSATION_ID \
  -H "Authorization: Bearer $TOKEN"
```

Successful response:

```text
HTTP 204 No Content
```

## Conversation Persistence

Conversation memory is managed by Spring AI Session
and persisted through its JDBC repository.

The database contains three primary tables.

| Table | Responsibility |
|---|---|
| AI_SESSION | Session metadata and expiration |
| AI_SESSION_INDEX | Indexed session attributes |
| AI_SESSION_EVENT | Conversation events and compaction boundaries |

Session identifiers follow this structure:

```text
{authenticated-subject}:{conversation-uuid}
```

The application also checks principal metadata before
returning or modifying stored conversations.

### Memory Compaction

The application uses window-based memory compaction.

- Turn count trigger: 5
- Preserved turns: 3
- Session time to live: 60 days

Compaction reduces the active conversation context sent
to the language model.

Historical events remain available for conversation history.

The turn-based window does not guarantee a fixed token count.

## MCP Integration

Credora AI consumes financial tools exposed by the
Credora MCP Server.

Default configuration:

```yaml
credora:
  chat:
    mcp-base-url: http://127.0.0.1:8081
    mcp-endpoint: /mcp
    mcp-timeout: 15s
```

Transport:

```text
Streamable HTTP
```

Tool execution flow:

```mermaid
sequenceDiagram
    participant U as User
    participant AI as Credora AI
    participant L as Ollama
    participant M as MCP Server
    participant C as Credora Core

    U->>AI: Authenticated chat request
    AI->>M: Initialize MCP client
    AI->>M: Discover available tools
    M-->>AI: Tool definitions
    AI->>L: Prompt and available tools
    L-->>AI: Tool call request
    AI->>M: Execute tool
    M->>C: Authorized financial API request
    C-->>M: Financial data
    M-->>AI: Tool result
    AI->>L: Conversation and tool result
    L-->>AI: Generated response
    AI-->>U: SSE response
```

The current implementation creates an MCP client for each
chat request to isolate user authentication credentials.

Spring's automatic MCP client initialization is disabled
because client creation is managed programmatically.

## HTTP Error Handling

| Status | Meaning |
|---|---|
| 400 | Invalid request or unsupported model |
| 401 | Missing or invalid authentication |
| 403 | Insufficient permissions |
| 404 | Conversation not found or inaccessible |

Failures after streaming begins are communicated through
the SSE error event.

## Testing

Run all tests:

```bash
./mvnw clean test
```

Run conversation unit tests:

```bash
./mvnw -Dtest=ConversationServiceTest test
```

The application context test requires a configured database
and RSA public key.

### Manual Verification Checklist

- [ ] Application starts successfully
- [ ] Liquibase migrations complete successfully
- [ ] Health endpoint returns UP
- [ ] Missing JWT returns 401
- [ ] Insufficient scope returns 403
- [ ] Configured models are returned
- [ ] Unsupported models return 400
- [ ] Streaming responses complete successfully
- [ ] Conversation history survives application restart
- [ ] Switching models preserves conversation history
- [ ] Conversation renaming works
- [ ] Conversation deletion works
- [ ] Users cannot access each other's conversations
- [ ] MCP tools are discovered successfully
- [ ] Wallet information matches Credora Core
- [ ] MCP connection failures are handled
- [ ] Stream cancellation releases MCP resources

## Security Considerations

- Never commit access tokens or database credentials.
- Never store private signing keys in this application.
- Never send JWT credentials to the language model.
- Always enforce financial permissions in backend services.
- Avoid logging customer financial data and complete prompts.
- Use HTTPS outside local development.
- Use dedicated test accounts and synthetic financial data.
- Use audience-specific delegated credentials for downstream
  services in production.

## Current Limitations

This application is an educational MVP.

- MCP discovery occurs for each chat request.
- Chat execution currently depends on MCP availability.
- Conversation history is not paginated.
- Model availability is not checked against Ollama at startup.
- Advanced guardrails are not implemented.
- Production-grade token delegation is pending.
- Automated conversation retention cleanup requires further work.
- Full end-to-end testing is pending.

## Roadmap

### Knowledge Retrieval

- [ ] Embedding generation
- [ ] PostgreSQL and pgvector
- [ ] Document ingestion
- [ ] Chunking
- [ ] Semantic search
- [ ] Retrieval-Augmented Generation
- [ ] Source citations
- [ ] Hybrid search
- [ ] Reranking

### Agentic AI

- [ ] Intent classification
- [ ] Agent workflows
- [ ] Human-in-the-loop
- [ ] Multi-agent orchestration

### AI Platform Engineering

- [ ] Model routing
- [ ] Semantic caching
- [ ] Token management
- [ ] AI evaluation
- [ ] Distributed tracing
- [ ] AI observability
- [ ] Production deployment

## References

- https://docs.spring.io/spring-ai/reference/
- https://docs.spring.io/spring-boot/
- https://docs.ollama.com/
- https://modelcontextprotocol.io/
- https://github.com/pgvector/pgvector