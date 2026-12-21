package com.careerflow.profile.service;

import com.careerflow.common.api.ForbiddenException;
import com.careerflow.common.test.TestAuthSupport;
import com.careerflow.profile.dto.CreateCandidateProfileRequest;
import com.careerflow.profile.entity.CandidateProfile;
import com.careerflow.profile.repository.CandidateProfileRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CandidateProfileInternalAccessTest {

    @AfterEach
    void tearDown() {
        TestAuthSupport.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void internalCallsCanReadAnyProfileAndSkipOwnerAssignment() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("internal", null, List.of(new SimpleGrantedAuthority("ROLE_INTERNAL")))
        );
        CandidateProfileRepository repository = mock(CandidateProfileRepository.class);
        CandidateProfileService service = new CandidateProfileService(repository);
        CandidateProfile profile = new CandidateProfile();
        profile.setFullName("Jane");
        profile.setProfessionalTitle("Engineer");
        profile.setEmail("jane@example.com");
        when(repository.save(any(CandidateProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findAll()).thenReturn(List.of(profile));
        when(repository.findById(any())).thenReturn(Optional.of(profile));

        var created = service.create(new CreateCandidateProfileRequest(
                "Jane", "Engineer", "jane@example.com", null, null, null, null, null, null
        ));
        assertThat(created.fullName()).isEqualTo("Jane");
        assertThat(service.findAll()).hasSize(1);
        UUID id = UUID.randomUUID();
        assertThat(service.findById(id).fullName()).isEqualTo("Jane");
        service.delete(id);
        verify(repository).delete(profile);

        UUID missing = UUID.randomUUID();
        when(repository.findById(missing)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findById(missing))
                .isInstanceOf(com.careerflow.profile.exception.ProfileNotFoundException.class);
    }

    @Test
    void updateRejectsProfileOwnedByAnotherUser() {
        UUID ownerId = TestAuthSupport.authenticateTestUser();
        CandidateProfileRepository repository = mock(CandidateProfileRepository.class);
        CandidateProfileService service = new CandidateProfileService(repository);
        CandidateProfile profile = new CandidateProfile();
        profile.setOwnerId(UUID.randomUUID());
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndOwnerId(id, ownerId)).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> service.update(id, new CreateCandidateProfileRequest(
                "Jane", "Engineer", "jane@example.com", null, null, null, null, null, null
        ))).isInstanceOf(ForbiddenException.class);
    }
}
