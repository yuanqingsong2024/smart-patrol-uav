package com.smartpatrol.shared.realtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;

class WebSocketAuthInterceptorTest {
    @Test
    void shouldRejectWhenAuthRequiredAndNoToken() {
        WebSocketGatewayProperties properties = new WebSocketGatewayProperties();
        properties.setAuthRequired(true);
        WebSocketAuthInterceptor interceptor = new WebSocketAuthInterceptor(properties);

        ServerHttpRequest request = new ServletServerHttpRequest(buildRequest("/ws/tasks", "projectId=demo"));
        Map<String, Object> attributes = new HashMap<>();

        boolean result = interceptor.beforeHandshake(request, null, null, attributes);

        assertFalse(result);
        assertTrue(attributes.isEmpty());
    }

    @Test
    void shouldAllowAnonymousWhenAuthNotRequired() {
        WebSocketGatewayProperties properties = new WebSocketGatewayProperties();
        properties.setAuthRequired(false);
        WebSocketAuthInterceptor interceptor = new WebSocketAuthInterceptor(properties);

        ServerHttpRequest request = new ServletServerHttpRequest(buildRequest("/ws/tasks", "projectId=demo"));
        Map<String, Object> attributes = new HashMap<>();

        boolean result = interceptor.beforeHandshake(request, null, null, attributes);

        assertTrue(result);
        assertEquals("anonymous", attributes.get("userId"));
        assertEquals("demo", attributes.get("projectId"));
    }

    private MockHttpServletRequest buildRequest(String uri, String query) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setQueryString(query);
        return request;
    }
}
