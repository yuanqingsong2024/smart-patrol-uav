package com.smartpatrol.shared.realtime;

import cn.dev33.satoken.stp.StpUtil;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

public class WebSocketAuthInterceptor implements HandshakeInterceptor {
    private final WebSocketGatewayProperties properties;

    public WebSocketAuthInterceptor(WebSocketGatewayProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean beforeHandshake(
        ServerHttpRequest request,
        ServerHttpResponse response,
        WebSocketHandler wsHandler,
        Map<String, Object> attributes
    ) {
        String token = resolveToken(request.getHeaders(), request.getURI());
        if (token == null || token.isBlank()) {
            if (properties.isAuthRequired()) {
                return false;
            }
            attributes.put("userId", "anonymous");
            attributes.put("projectId", resolveQueryParam(request.getURI(), "projectId"));
            return true;
        }
        try {
            Object loginId = StpUtil.getLoginIdByToken(token);
            attributes.put("userId", loginId == null ? "unknown" : String.valueOf(loginId));
            attributes.put("projectId", resolveQueryParam(request.getURI(), "projectId"));
            return true;
        } catch (Exception ex) {
            return !properties.isAuthRequired();
        }
    }

    @Override
    public void afterHandshake(
        ServerHttpRequest request,
        ServerHttpResponse response,
        WebSocketHandler wsHandler,
        Exception exception
    ) {
        // no-op
    }

    private String resolveToken(HttpHeaders headers, URI uri) {
        String authorization = headers.getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.toLowerCase().startsWith("bearer ")) {
            return authorization.substring("bearer ".length()).trim();
        }
        String token = resolveQueryParam(uri, "token");
        if (token == null || token.isBlank()) {
            token = resolveQueryParam(uri, "access_token");
        }
        return token;
    }

    private String resolveQueryParam(URI uri, String key) {
        if (uri == null || uri.getQuery() == null || uri.getQuery().isBlank()) {
            return null;
        }
        String[] parts = uri.getQuery().split("&");
        for (String part : parts) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2 && pair[0].equals(key)) {
                return pair[1];
            }
        }
        return null;
    }
}
