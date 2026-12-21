package com.careerflow.workflow.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistration;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WebSocketConfigTest {

    @Test
    void registerWebSocketHandlersAddsStatusEndpoint() {
        WorkflowStatusWebSocketHandler handler = mock(WorkflowStatusWebSocketHandler.class);
        WorkflowWebSocketAuthInterceptor interceptor = mock(WorkflowWebSocketAuthInterceptor.class);
        WebSocketHandlerRegistry registry = mock(WebSocketHandlerRegistry.class);
        WebSocketHandlerRegistration registration = mock(WebSocketHandlerRegistration.class);
        when(registry.addHandler(handler, "/ws/workflows/status")).thenReturn(registration);
        when(registration.addInterceptors(interceptor)).thenReturn(registration);
        when(registration.setAllowedOriginPatterns(any(String[].class))).thenReturn(registration);

        new WebSocketConfig(handler, interceptor).registerWebSocketHandlers(registry);

        verify(registry).addHandler(handler, "/ws/workflows/status");
        verify(registration).addInterceptors(interceptor);
        verify(registration).setAllowedOriginPatterns(
                eq("http://localhost:5173"),
                eq("http://localhost:5174"),
                eq("http://localhost:3000")
        );
    }
}
