package com.careerflow.workflow.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WorkflowStatusWebSocketHandlerTest {

    private final WorkflowStatusWebSocketHandler handler = new WorkflowStatusWebSocketHandler();

    @Test
    void broadcastSendsMessageToSubscribedSession() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status?processInstanceKey=100"));
        when(session.isOpen()).thenReturn(true);
        AtomicReference<TextMessage> sent = new AtomicReference<>();
        doAnswer(invocation -> {
            sent.set(invocation.getArgument(0));
            return null;
        }).when(session).sendMessage(any(TextMessage.class));

        handler.afterConnectionEstablished(session);
        handler.broadcast(100L, "{\"status\":\"RUNNING\"}");

        assertThat(sent.get()).isNotNull();
        assertThat(sent.get().getPayload()).isEqualTo("{\"status\":\"RUNNING\"}");
    }

    @Test
    void connectionWithoutProcessInstanceKeyIsClosed() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status"));

        handler.afterConnectionEstablished(session);

        verify(session).close(CloseStatus.BAD_DATA);
    }

    @Test
    void afterConnectionClosedRemovesSession() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status?processInstanceKey=200"));
        when(session.isOpen()).thenReturn(true);

        handler.afterConnectionEstablished(session);
        handler.afterConnectionClosed(session, CloseStatus.NORMAL);
        handler.broadcast(200L, "{\"status\":\"COMPLETED\"}");

        verify(session, never()).sendMessage(any());
    }

    @Test
    void broadcastDropsClosedAndFailingSessions() throws Exception {
        WebSocketSession closed = mock(WebSocketSession.class);
        when(closed.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status?processInstanceKey=300"));
        when(closed.isOpen()).thenReturn(false);
        handler.afterConnectionEstablished(closed);
        handler.broadcast(300L, "status");
        verify(closed, never()).sendMessage(any());

        WebSocketSession failing = mock(WebSocketSession.class);
        when(failing.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status?processInstanceKey=301"));
        when(failing.isOpen()).thenReturn(true);
        doThrow(new IllegalStateException("closed")).when(failing).sendMessage(any());
        handler.afterConnectionEstablished(failing);
        handler.broadcast(301L, "status");
        handler.broadcast(999L, "missing");

        WebSocketSession invalid = mock(WebSocketSession.class);
        when(invalid.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status?processInstanceKey=bad"));
        handler.afterConnectionEstablished(invalid);
        verify(invalid).close(CloseStatus.BAD_DATA);

        WebSocketSession brokenClose = mock(WebSocketSession.class);
        when(brokenClose.getUri()).thenReturn(null);
        doThrow(new IllegalStateException("already closed")).when(brokenClose).close(CloseStatus.BAD_DATA);
        handler.afterConnectionEstablished(brokenClose);

        WebSocketSession otherQuery = mock(WebSocketSession.class);
        when(otherQuery.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status?foo=1&processInstanceKey=bad"));
        handler.afterConnectionEstablished(otherQuery);
        verify(otherQuery).close(CloseStatus.BAD_DATA);

        WebSocketSession missingKey = mock(WebSocketSession.class);
        when(missingKey.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status?foo=1"));
        handler.afterConnectionEstablished(missingKey);
        verify(missingKey).close(CloseStatus.BAD_DATA);

        WebSocketSession bareKey = mock(WebSocketSession.class);
        when(bareKey.getUri()).thenReturn(URI.create("ws://localhost/ws/workflows/status?processInstanceKey"));
        handler.afterConnectionEstablished(bareKey);
        verify(bareKey).close(CloseStatus.BAD_DATA);
    }
}
