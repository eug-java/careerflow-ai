package com.careerflow.workflow.entity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowStatusEntityTest {

    @Test
    void updateChangesStatusMessageAndTimestamp() {
        WorkflowStatusEntity entity = new WorkflowStatusEntity(
                100L,
                "document-generation-process",
                "RUNNING",
                "Started",
                UUID.randomUUID()
        );

        entity.update("COMPLETED", "Done");

        assertThat(entity.getStatus()).isEqualTo("COMPLETED");
        assertThat(entity.getMessage()).isEqualTo("Done");
        assertThat(entity.getProcessInstanceKey()).isEqualTo(100L);
        assertThat(entity.getProcessId()).isEqualTo("document-generation-process");
        assertThat(entity.getOwnerId()).isNotNull();
        assertThat(entity.getUpdatedAt()).isNotNull();
    }

    @Test
    void jpaConstructorIsAvailable() throws Exception {
        var constructor = WorkflowStatusEntity.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        assertThat(constructor.newInstance()).isNotNull();
    }
}
