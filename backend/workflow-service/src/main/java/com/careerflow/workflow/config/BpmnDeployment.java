/*************************************
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Evgenii Buianov
 */

package com.careerflow.workflow.config;

import io.camunda.client.CamundaClient;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class BpmnDeployment {

    private static final Logger log =
            LoggerFactory.getLogger(BpmnDeployment.class);

    private final CamundaClient camundaClient;
    private final int maxAttempts;
    private final long retryDelayMs;

    @Autowired
    public BpmnDeployment(CamundaClient camundaClient) {
        this(camundaClient, 20, 5000);
    }

    BpmnDeployment(CamundaClient camundaClient, int maxAttempts, long retryDelayMs) {
        this.camundaClient = camundaClient;
        this.maxAttempts = maxAttempts;
        this.retryDelayMs = retryDelayMs;
    }

    @PostConstruct
    public void deploy() throws Exception {

        Exception lastException = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {

            try (
                    var inputStream =
                            new ClassPathResource(
                                    "bpmn/document-generation-process.bpmn"
                            ).getInputStream()
            ) {

                camundaClient.newDeployResourceCommand()
                        .addResourceStream(
                                inputStream,
                                "document-generation-process.bpmn"
                        )
                        .send()
                        .join();

                log.info(
                        "BPMN process deployed successfully on attempt {}",
                        attempt
                );

                return;

            } catch (Exception e) {

                lastException = e;

                log.warn(
                        "BPMN deployment attempt {} failed: {}. Retrying in 5 seconds...",
                        attempt,
                        e.getMessage()
                );

                Thread.sleep(retryDelayMs);
            }
        }

        throw lastException;
    }
}
