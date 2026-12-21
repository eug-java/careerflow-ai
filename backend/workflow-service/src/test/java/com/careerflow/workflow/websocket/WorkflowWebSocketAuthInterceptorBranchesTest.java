package com.careerflow.workflow.websocket;

import com.careerflow.workflow.entity.WorkflowStatusEntity;
import com.careerflow.workflow.repository.WorkflowStatusRepository;
import com.careerflow.workflow.security.WorkflowJwtValidator;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockServletContext;

import java.net.URI;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WorkflowWebSocketAuthInterceptorBranchesTest {

    @Test
    void rejectsMissingMalformedAndUnauthorizedHandshakes() {
        WorkflowJwtValidator jwtValidator = mock(WorkflowJwtValidator.class);
        WorkflowStatusRepository repository = mock(WorkflowStatusRepository.class);
        WorkflowWebSocketAuthInterceptor interceptor = new WorkflowWebSocketAuthInterceptor(jwtValidator, repository);

        assertThat(handshake(interceptor, "/ws/workflows/status", null)).isFalse();
        assertThat(handshake(interceptor, "/ws/workflows/status?processInstanceKey=abc&token=jwt", null)).isFalse();
        assertThat(handshake(interceptor, "/ws/workflows/status?processInstanceKey=100", null)).isFalse();
        assertThat(handshake(interceptor, "/ws/workflows/status?foo&token=jwt", null)).isFalse();
        assertThat(handshake(interceptor, "/ws/workflows/status?processInstanceKey=100&other=1", null)).isFalse();
        assertThat(handshake(interceptor, "/ws/workflows/status?other=1&token=jwt", null)).isFalse();

        when(repository.findById(100L)).thenReturn(Optional.empty());
        when(jwtValidator.validateAndExtractUserId("jwt")).thenReturn(UUID.randomUUID());
        assertThat(handshake(interceptor, "/ws/workflows/status?processInstanceKey=100&token=jwt", null)).isFalse();

        UUID ownerId = UUID.randomUUID();
        when(jwtValidator.validateAndExtractUserId("header-jwt")).thenReturn(ownerId);
        when(repository.findById(100L)).thenReturn(Optional.of(
                new WorkflowStatusEntity(100L, "process", "RUNNING", "Started", ownerId)
        ));
        assertThat(handshake(interceptor, "/ws/workflows/status?processInstanceKey=100", "Bearer header-jwt")).isTrue();
        when(jwtValidator.validateAndExtractUserId("jwt")).thenReturn(ownerId);
        assertThat(handshake(interceptor, "/ws/workflows/status?processInstanceKey=100&token=jwt", "Basic nope")).isTrue();

        when(repository.findById(100L)).thenReturn(Optional.of(
                new WorkflowStatusEntity(100L, "process", "RUNNING", "Started", UUID.randomUUID())
        ));
        assertThat(handshake(interceptor, "/ws/workflows/status?processInstanceKey=100&token=jwt", null)).isFalse();

        when(repository.findById(100L)).thenReturn(Optional.of(
                new WorkflowStatusEntity(100L, "process", "RUNNING", "Started", null)
        ));
        assertThat(handshake(interceptor, "/ws/workflows/status?processInstanceKey=100&token=jwt", null)).isFalse();

        interceptor.afterHandshake(mock(ServerHttpRequest.class), null, null, null);
    }

    @Test
    void rejectsRequestWithoutQuery() {
        WorkflowWebSocketAuthInterceptor interceptor = new WorkflowWebSocketAuthInterceptor(
                mock(WorkflowJwtValidator.class),
                mock(WorkflowStatusRepository.class)
        );
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(request.getURI()).thenReturn(URI.create("ws://localhost/ws/workflows/status"));

        assertThat(interceptor.beforeHandshake(request, null, null, new HashMap<>())).isFalse();
    }

    private static boolean handshake(WorkflowWebSocketAuthInterceptor interceptor, String path, String authorization) {
        int queryIndex = path.indexOf('?');
        String requestPath = queryIndex >= 0 ? path.substring(0, queryIndex) : path;
        MockHttpServletRequest servletRequest = new MockHttpServletRequest(new MockServletContext(), "GET", requestPath);
        servletRequest.setQueryString(queryIndex >= 0 ? path.substring(queryIndex + 1) : null);
        if (authorization != null) {
            servletRequest.addHeader(HttpHeaders.AUTHORIZATION, authorization);
        }
        return interceptor.beforeHandshake(
                new org.springframework.http.server.ServletServerHttpRequest(servletRequest),
                null,
                null,
                new HashMap<>()
        );
    }
}
