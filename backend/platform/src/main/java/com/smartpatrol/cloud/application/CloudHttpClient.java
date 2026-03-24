package com.smartpatrol.cloud.application;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class CloudHttpClient {
    private final CloudAdapterProperties properties;
    private final HttpClient httpClient;

    public CloudHttpClient(CloudAdapterProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(Math.max(1, properties.getHttp().getConnectTimeoutSeconds())))
            .build();
    }

    public CloudHttpResult postJson(String path, String body, Map<String, String> headers)
        throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(resolveUri(path))
            .timeout(Duration.ofSeconds(Math.max(1, properties.getHttp().getRequestTimeoutSeconds())))
            .header("Content-Type", "application/json");
        if (headers != null) {
            headers.forEach(builder::header);
        }
        String payload = body == null ? "" : body;
        HttpResponse<String> response = httpClient.send(
            builder.POST(HttpRequest.BodyPublishers.ofString(payload)).build(),
            HttpResponse.BodyHandlers.ofString()
        );
        return new CloudHttpResult(response.statusCode(), response.body());
    }

    private URI resolveUri(String path) {
        String base = properties.getHttp().getBaseUrl();
        if (base == null || base.isBlank()) {
            throw new IllegalStateException("cloud.adapter.http.base-url not configured");
        }
        String normalizedBase = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        String normalizedPath = path == null ? "" : path.trim();
        if (!normalizedPath.isEmpty() && !normalizedPath.startsWith("/")) {
            normalizedPath = "/" + normalizedPath;
        }
        return URI.create(normalizedBase + normalizedPath);
    }
}
