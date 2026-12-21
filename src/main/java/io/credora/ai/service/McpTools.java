package io.credora.ai.service;

import io.credora.ai.config.ChatSettings;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.net.http.HttpRequest;
import java.util.function.Function;

@Service
@Slf4j
public class McpTools {
    private final ChatSettings settings;
    public McpTools(ChatSettings settings) { this.settings = settings; }

    public Flux<String> withTools(String token, Function<ToolCallback[], Flux<String>> run) {
        return Flux.usingWhen(
                Mono.fromSupplier(() -> create(token)),
                client -> Mono.fromCallable(() -> {
                    client.initialize();
                    ToolCallback[] tools = SyncMcpToolCallbackProvider.builder()
                            .mcpClients(client).build().getToolCallbacks();

                    log.info("Discovered {} MCP tools", tools.length);

                    if (tools.length == 0) throw new IllegalStateException("No MCP tools");
                    return tools;
                }).subscribeOn(Schedulers.boundedElastic()).flatMapMany(run),
                this::close);
    }

    private McpSyncClient create(String token) {
        var request = HttpRequest.newBuilder().setHeader("Authorization", "Bearer " + token);
        var transport = HttpClientStreamableHttpTransport.builder(settings.mcpBaseUrl())
                .endpoint(settings.mcpEndpoint()).requestBuilder(request).build();
        return McpClient.sync(transport).requestTimeout(settings.mcpTimeout()).build();
    }

    private Mono<Void> close(McpSyncClient client) {
        return Mono.<Void>fromRunnable(() -> client.closeGracefully())
                .subscribeOn(Schedulers.boundedElastic());
    }
}
