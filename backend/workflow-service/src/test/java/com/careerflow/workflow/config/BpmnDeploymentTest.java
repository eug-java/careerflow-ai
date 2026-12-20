package com.careerflow.workflow.config;

import io.camunda.client.CamundaClient;
import io.camunda.client.api.CamundaFuture;
import io.camunda.client.api.command.DeployResourceCommandStep1;
import io.camunda.client.api.response.DeploymentEvent;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BpmnDeploymentTest {

    @Test
    void deploySucceedsOnFirstAttempt() throws Exception {
        CamundaClient client = mock(CamundaClient.class);
        stubDeploy(client, false);

        new BpmnDeployment(client).deploy();

        verify(client).newDeployResourceCommand();
    }

    @Test
    void deployRetriesThenFails() {
        CamundaClient client = mock(CamundaClient.class);
        stubDeploy(client, true);

        assertThatThrownBy(() -> new BpmnDeployment(client, 2, 0).deploy())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("broker unavailable");
        verify(client, times(2)).newDeployResourceCommand();
    }

    @SuppressWarnings("unchecked")
    private static void stubDeploy(CamundaClient client, boolean fail) {
        DeployResourceCommandStep1 step1 = mock(DeployResourceCommandStep1.class);
        DeployResourceCommandStep1.DeployResourceCommandStep2 step2 =
                mock(DeployResourceCommandStep1.DeployResourceCommandStep2.class);
        CamundaFuture<DeploymentEvent> future = mock(CamundaFuture.class);
        when(client.newDeployResourceCommand()).thenReturn(step1);
        when(step1.addResourceStream(any(InputStream.class), anyString())).thenReturn(step2);
        when(step2.send()).thenReturn(future);
        if (fail) {
            when(future.join()).thenThrow(new IllegalStateException("broker unavailable"));
        } else {
            when(future.join()).thenReturn(mock(DeploymentEvent.class));
        }
    }
}
