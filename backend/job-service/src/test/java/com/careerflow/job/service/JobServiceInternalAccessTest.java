package com.careerflow.job.service;

import com.careerflow.job.dto.CreateJobRequest;
import com.careerflow.job.entity.JobDescription;
import com.careerflow.job.repository.JobRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JobServiceInternalAccessTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void internalCallsBypassOwnerChecks() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("internal", null, List.of(new SimpleGrantedAuthority("ROLE_INTERNAL")))
        );
        JobRepository repository = mock(JobRepository.class);
        JobService service = new JobService(repository);
        UUID id = UUID.randomUUID();
        JobDescription job = new JobDescription();
        job.setId(id);
        job.setTitle("Java");
        job.setCompanyName("CareerFlow");
        job.setCreatedAt(Instant.parse("2026-05-23T10:15:30Z"));
        when(repository.save(any(JobDescription.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findAll()).thenReturn(List.of(job));
        when(repository.findById(id)).thenReturn(Optional.of(job));

        var created = service.create(new CreateJobRequest(
                "Java", "CareerFlow", "Austin", "FULL_TIME",
                BigDecimal.ONE, BigDecimal.TEN, "USD", true, "Role", null
        ));
        assertThat(created.title()).isEqualTo("Java");
        assertThat(service.findAll()).hasSize(1);
        assertThat(service.findById(id).id()).isEqualTo(id);
        service.delete(id);
        verify(repository).delete(job);

        UUID missing = UUID.randomUUID();
        when(repository.findById(missing)).thenReturn(java.util.Optional.empty());
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.findById(missing))
                .isInstanceOf(com.careerflow.common.api.ResourceNotFoundException.class);
    }

    @Test
    void deleteRejectsJobOwnedByAnotherUser() {
        UUID ownerId = com.careerflow.common.test.TestAuthSupport.authenticateTestUser();
        JobRepository repository = mock(JobRepository.class);
        JobService service = new JobService(repository);
        UUID id = UUID.randomUUID();
        JobDescription job = new JobDescription();
        job.setId(id);
        job.setOwnerId(UUID.randomUUID());
        when(repository.findByIdAndOwnerId(id, ownerId)).thenReturn(java.util.Optional.of(job));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.delete(id))
                .isInstanceOf(com.careerflow.common.api.ForbiddenException.class);
        com.careerflow.common.test.TestAuthSupport.clear();
    }
}
