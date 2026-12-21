package com.careerflow.matching.entity;

import com.careerflow.matching.dto.ApplicationStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JobApplicationTest {

    @Test
    void lifecycleAssignsIdentityAndTracksUpdates() throws Exception {
        JobApplication application = new JobApplication();
        application.setOwnerId(UUID.randomUUID());
        application.setProfileId(UUID.randomUUID());
        application.setJobId(UUID.randomUUID());
        application.setStatus(ApplicationStatus.SAVED);
        application.setNotes("note");
        application.setAppliedAt(Instant.parse("2026-05-23T10:00:00Z"));

        var persist = JobApplication.class.getDeclaredMethod("prePersist");
        persist.setAccessible(true);
        persist.invoke(application);
        var update = JobApplication.class.getDeclaredMethod("preUpdate");
        update.setAccessible(true);
        update.invoke(application);

        assertThat(application.getId()).isNotNull();
        assertThat(application.getOwnerId()).isNotNull();
        assertThat(application.getProfileId()).isNotNull();
        assertThat(application.getJobId()).isNotNull();
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SAVED);
        assertThat(application.getNotes()).isEqualTo("note");
        assertThat(application.getAppliedAt()).isNotNull();
        assertThat(application.getCreatedAt()).isNotNull();
        assertThat(application.getUpdatedAt()).isNotNull();
    }
}
