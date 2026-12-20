package com.careerflow.workflow.worker;

import com.careerflow.workflow.client.AiGenerationClient;
import com.careerflow.workflow.client.GenerateContentResponse;
import com.careerflow.workflow.event.DocumentGeneratedEventPublisher;
import com.careerflow.workflow.service.WorkflowStatusService;
import io.camunda.client.CamundaClient;
import io.camunda.client.api.CamundaFuture;
import io.camunda.client.api.command.CompleteJobCommandStep1;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.response.CompleteJobResponse;
import io.camunda.client.api.worker.JobHandler;
import io.camunda.client.api.worker.JobWorker;
import io.camunda.client.api.worker.JobWorkerBuilderStep1;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ManualZeebeWorkersTest {

    @Test
    void workersGeneratePublishAndMarkFailures() throws Exception {
        CamundaClient camundaClient = mock(CamundaClient.class);
        DocumentGeneratedEventPublisher publisher = mock(DocumentGeneratedEventPublisher.class);
        WorkflowStatusService statusService = mock(WorkflowStatusService.class);
        AiGenerationClient aiGenerationClient = mock(AiGenerationClient.class);
        List<JobHandler> handlers = register(camundaClient, publisher, statusService, aiGenerationClient);

        UUID profileId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        ActivatedJob job = job(Map.of(
                "profileId", profileId.toString(),
                "jobId", jobId.toString(),
                "documentType", "RESUME",
                "ownerId", ownerId.toString(),
                "generatedContent", "resume"
        ));
        when(aiGenerationClient.generateContent(profileId, jobId, "RESUME", ownerId))
                .thenReturn(new GenerateContentResponse(profileId, jobId, "RESUME", "AI", "gpt-4o-mini", "resume"));
        stubComplete(camundaClient);

        handlers.get(0).handle(camundaClient, job);
        handlers.get(1).handle(camundaClient, job);

        verify(statusService).markCompleted(99L);

        when(aiGenerationClient.generateContent(profileId, jobId, "RESUME", ownerId))
                .thenReturn(new GenerateContentResponse(profileId, jobId, "RESUME", "AI", "gpt-4o-mini", null));
        assertThatThrownBy(() -> handlers.get(0).handle(camundaClient, job)).isInstanceOf(NullPointerException.class);
        verify(statusService).markFailed(org.mockito.ArgumentMatchers.eq(99L), org.mockito.ArgumentMatchers.isNull());

        when(aiGenerationClient.generateContent(any(), any(), any(), any())).thenThrow(new IllegalStateException("ai down"));
        assertThatThrownBy(() -> handlers.get(0).handle(camundaClient, job)).isInstanceOf(IllegalStateException.class);
        verify(statusService).markFailed(99L, "ai down");
    }

    @Test
    void publishWorkerMarksFailureWhenEventPublishFails() throws Exception {
        CamundaClient camundaClient = mock(CamundaClient.class);
        DocumentGeneratedEventPublisher publisher = mock(DocumentGeneratedEventPublisher.class);
        WorkflowStatusService statusService = mock(WorkflowStatusService.class);
        List<JobHandler> handlers = register(camundaClient, publisher, statusService, mock(AiGenerationClient.class));
        ActivatedJob job = job(Map.of(
                "profileId", UUID.randomUUID().toString(),
                "jobId", UUID.randomUUID().toString(),
                "documentType", "RESUME",
                "ownerId", UUID.randomUUID().toString(),
                "generatedContent", "resume"
        ));
        org.mockito.Mockito.doThrow(new IllegalStateException("kafka down")).when(publisher).publish(any());

        assertThatThrownBy(() -> handlers.get(1).handle(camundaClient, job)).hasMessageContaining("kafka down");
        verify(statusService).markFailed(99L, "kafka down");
    }

    @Test
    void publishWorkerLogsZeroLengthWhenContentMissing() throws Exception {
        CamundaClient camundaClient = mock(CamundaClient.class);
        DocumentGeneratedEventPublisher publisher = mock(DocumentGeneratedEventPublisher.class);
        WorkflowStatusService statusService = mock(WorkflowStatusService.class);
        List<JobHandler> handlers = register(camundaClient, publisher, statusService, mock(AiGenerationClient.class));
        java.util.HashMap<String, Object> variables = new java.util.HashMap<>();
        variables.put("profileId", UUID.randomUUID().toString());
        variables.put("jobId", UUID.randomUUID().toString());
        variables.put("documentType", "RESUME");
        variables.put("ownerId", UUID.randomUUID().toString());
        variables.put("generatedContent", null);
        ActivatedJob job = job(variables);
        stubComplete(camundaClient);

        handlers.get(1).handle(camundaClient, job);

        verify(publisher).publish(any());
        verify(statusService).markCompleted(99L);
    }

    private static List<JobHandler> register(CamundaClient camundaClient) {
        return register(
                camundaClient,
                mock(DocumentGeneratedEventPublisher.class),
                mock(WorkflowStatusService.class),
                mock(AiGenerationClient.class)
        );
    }

    private static List<JobHandler> register(
            CamundaClient camundaClient,
            DocumentGeneratedEventPublisher publisher,
            WorkflowStatusService statusService,
            AiGenerationClient aiGenerationClient
    ) {
        JobWorkerBuilderStep1 step1 = mock(JobWorkerBuilderStep1.class);
        JobWorkerBuilderStep1.JobWorkerBuilderStep2 step2 = mock(JobWorkerBuilderStep1.JobWorkerBuilderStep2.class);
        JobWorkerBuilderStep1.JobWorkerBuilderStep3 step3 = mock(JobWorkerBuilderStep1.JobWorkerBuilderStep3.class);
        List<JobHandler> handlers = new ArrayList<>();
        when(camundaClient.newWorker()).thenReturn(step1);
        when(step1.jobType(anyString())).thenReturn(step2);
        when(step2.handler(any())).thenAnswer(invocation -> {
            handlers.add(invocation.getArgument(0));
            return step3;
        });
        when(step3.name(anyString())).thenReturn(step3);
        when(step3.open()).thenReturn(mock(JobWorker.class));

        new ManualZeebeWorkers(camundaClient, publisher, statusService, aiGenerationClient).startWorkers();
        assertThat(handlers).hasSize(2);
        return handlers;
    }

    private static ActivatedJob job(Map<String, Object> variables) {
        ActivatedJob job = mock(ActivatedJob.class);
        when(job.getVariablesAsMap()).thenReturn(variables);
        when(job.getKey()).thenReturn(7L);
        when(job.getProcessInstanceKey()).thenReturn(99L);
        return job;
    }

    @SuppressWarnings("unchecked")
    private static void stubComplete(CamundaClient camundaClient) {
        CompleteJobCommandStep1 command = mock(CompleteJobCommandStep1.class);
        CamundaFuture<CompleteJobResponse> future = mock(CamundaFuture.class);
        when(camundaClient.newCompleteCommand(anyLong())).thenReturn(command);
        when(command.variables(any(Map.class))).thenReturn(command);
        when(command.send()).thenReturn(future);
        when(future.join()).thenReturn(mock(CompleteJobResponse.class));
    }
}
