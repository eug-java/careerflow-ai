package com.careerflow.workflow.controller;

import com.careerflow.common.test.TestAuthSupport;
import com.careerflow.workflow.client.JobClient;
import com.careerflow.workflow.client.ProfileClient;
import com.careerflow.workflow.dto.StartDocumentGenerationWorkflowRequest;
import com.careerflow.workflow.dto.WorkflowListItem;
import com.careerflow.workflow.dto.WorkflowStatus;
import com.careerflow.workflow.service.WorkflowStatusService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowControllerTest {

    @Mock
    private io.camunda.client.CamundaClient camundaClient;

    @Mock
    private WorkflowStatusService workflowStatusService;

    @Mock
    private ProfileClient profileClient;

    @Mock
    private JobClient jobClient;

    @InjectMocks
    private WorkflowController controller;

    @AfterEach
    void tearDown() {
        TestAuthSupport.clear();
    }

    @Test
    void startDocumentGenerationRejectsInaccessibleProfile() {
        TestAuthSupport.authenticateTestUser();
        UUID profileId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        StartDocumentGenerationWorkflowRequest request =
                new StartDocumentGenerationWorkflowRequest(profileId, jobId, "RESUME");
        WebClientResponseException notFound = WebClientResponseException.create(
                404,
                "Not Found",
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8
        );
        doThrow(notFound).when(profileClient).assertAccessible(profileId);

        assertThatThrownBy(() -> controller.startDocumentGeneration(request))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getReason()).contains("not found or not accessible");
                });

        verify(profileClient).assertAccessible(profileId);

        doThrow(notFound).when(jobClient).assertAccessible(jobId);
        org.mockito.Mockito.doNothing().when(profileClient).assertAccessible(profileId);
        assertThatThrownBy(() -> controller.startDocumentGeneration(request))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void getStatusDelegatesToService() {
        TestAuthSupport.authenticateTestUser();
        WorkflowStatus expected = new WorkflowStatus(100L, "document-generation-process", "RUNNING", "Started");
        when(workflowStatusService.getStatus(100L)).thenReturn(expected);

        WorkflowStatus actual = controller.getStatus(100L);

        assertThat(actual).isEqualTo(expected);
        verify(workflowStatusService).getStatus(100L);
    }

    @Test
    void startDocumentGenerationCreatesWorkflowInstance() {
        UUID ownerId = TestAuthSupport.authenticateTestUser();
        UUID profileId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        stubCreateInstance(100L);

        var response = controller.startDocumentGeneration(
                new StartDocumentGenerationWorkflowRequest(profileId, jobId, "RESUME")
        );

        assertThat(response.processInstanceKey()).isEqualTo(100L);
        assertThat(response.processId()).isEqualTo("document-generation-process");
        verify(workflowStatusService).markStarted(100L, "document-generation-process", ownerId);
    }

    @Test
    void startBatchDocumentGenerationStartsOneWorkflowPerJob() {
        TestAuthSupport.authenticateTestUser();
        UUID profileId = UUID.randomUUID();
        UUID firstJob = UUID.randomUUID();
        UUID secondJob = UUID.randomUUID();
        stubCreateInstance(200L);

        var response = controller.startBatchDocumentGeneration(
                new com.careerflow.workflow.dto.StartBatchDocumentGenerationRequest(
                        profileId, java.util.List.of(firstJob, secondJob), "RESUME"
                )
        );

        assertThat(response.workflows()).hasSize(2);
    }

    @Test
    void listWorkflowsDelegatesToService() {
        List<WorkflowListItem> expected = List.of(
                new WorkflowListItem(100L, "document-generation-process", "RUNNING", "Started", Instant.now())
        );
        when(workflowStatusService.listForCurrentUser(null)).thenReturn(expected);

        List<WorkflowListItem> actual = controller.listWorkflows(null);

        assertThat(actual).isEqualTo(expected);
        verify(workflowStatusService).listForCurrentUser(null);
    }

    @SuppressWarnings("unchecked")
    private void stubCreateInstance(long processInstanceKey) {
        var step1 = org.mockito.Mockito.mock(io.camunda.client.api.command.CreateProcessInstanceCommandStep1.class);
        var step2 = org.mockito.Mockito.mock(
                io.camunda.client.api.command.CreateProcessInstanceCommandStep1.CreateProcessInstanceCommandStep2.class
        );
        var step3 = org.mockito.Mockito.mock(
                io.camunda.client.api.command.CreateProcessInstanceCommandStep1.CreateProcessInstanceCommandStep3.class
        );
        var event = org.mockito.Mockito.mock(io.camunda.client.api.response.ProcessInstanceEvent.class);
        io.camunda.client.api.CamundaFuture<io.camunda.client.api.response.ProcessInstanceEvent> future =
                org.mockito.Mockito.mock(io.camunda.client.api.CamundaFuture.class);
        when(camundaClient.newCreateInstanceCommand()).thenReturn(step1);
        when(step1.bpmnProcessId("document-generation-process")).thenReturn(step2);
        when(step2.latestVersion()).thenReturn(step3);
        when(step3.variables(org.mockito.ArgumentMatchers.anyMap())).thenReturn(step3);
        when(step3.send()).thenReturn(future);
        when(future.join()).thenReturn(event);
        when(event.getProcessInstanceKey()).thenReturn(processInstanceKey);
        when(event.getBpmnProcessId()).thenReturn("document-generation-process");
    }
}
