package com.careerflow.workflow.config;

import io.camunda.client.CamundaClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;

@Configuration
public class ZeebeClientConfig {

    @Bean(destroyMethod = "close")
    public CamundaClient camundaClient(
            @Value("${camunda.client.grpc-address}") String grpcAddress,
            @Value("${camunda.client.rest-address}") String restAddress
    ) {
        return CamundaClient.newClientBuilder()
                .grpcAddress(URI.create(grpcAddress))
                .restAddress(URI.create(restAddress))
                .preferRestOverGrpc(false)
                .build();
    }
}
