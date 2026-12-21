package com.careerflow.auth.service;

import com.careerflow.auth.config.GitHubOAuthProperties;
import com.careerflow.auth.dto.LoginResponse;
import com.careerflow.auth.entity.OAuthIdentityEntity;
import com.careerflow.auth.entity.UserAccountEntity;
import com.careerflow.auth.repository.OAuthIdentityRepository;
import com.careerflow.auth.repository.UserAccountRepository;
import com.careerflow.auth.security.JwtTokenService;
import com.careerflow.auth.security.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
class GitHubOAuthServiceTest {

    @Mock
    private OAuthIdentityRepository oauthIdentityRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private RefreshTokenService refreshTokenService;

    private GitHubOAuthService createService(GitHubOAuthProperties properties) {
        return new GitHubOAuthService(
                properties,
                oauthIdentityRepository,
                userAccountRepository,
                jwtTokenService,
                refreshTokenService
        );
    }

    @Test
    void isEnabledShouldBeFalseWhenClientIdMissing() {
        GitHubOAuthService service = createService(
                new GitHubOAuthProperties("", "secret", "http://localhost/callback")
        );

        assertThat(service.isEnabled()).isFalse();
    }

    @Test
    void isEnabledShouldBeTrueWhenFullyConfigured() {
        GitHubOAuthService service = createService(
                new GitHubOAuthProperties("client-id", "client-secret", "http://localhost/callback")
        );

        assertThat(service.isEnabled()).isTrue();
    }

    @Test
    void authenticateShouldRejectWhenNotConfigured() {
        GitHubOAuthService service = createService(
                new GitHubOAuthProperties("", "secret", "http://localhost/callback")
        );

        assertThatThrownBy(() -> service.authenticate("code"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("GitHub OAuth is not configured");
    }

    @Test
    void authenticateShouldReturnExistingLinkedUser() {
        Fixture fixture = fixture();
        UUID userId = UUID.randomUUID();
        fixture.expectGitHub("octocat", 42);
        when(oauthIdentityRepository.findByProviderAndProviderSubject("github", "42"))
                .thenReturn(Optional.of(new OAuthIdentityEntity("github", "42", userId)));
        when(jwtTokenService.generateToken("octocat", userId)).thenReturn("access");
        when(refreshTokenService.issueRefreshToken("octocat", userId)).thenReturn("refresh");
        when(jwtTokenService.expiresInSeconds()).thenReturn(3600L);

        LoginResponse response = fixture.service.authenticate("code");

        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.refreshToken()).isEqualTo("refresh");
        fixture.verifyServers();
    }

    @Test
    void authenticateShouldLinkExistingUsername() {
        Fixture fixture = fixture();
        UUID userId = UUID.randomUUID();
        fixture.expectGitHub("Jane.Doe", 7);
        when(oauthIdentityRepository.findByProviderAndProviderSubject("github", "7")).thenReturn(Optional.empty());
        when(userAccountRepository.findByUsername("jane_doe"))
                .thenReturn(Optional.of(new UserAccountEntity(userId, "jane_doe", "hash")));
        when(jwtTokenService.generateToken("jane_doe", userId)).thenReturn("access");
        when(refreshTokenService.issueRefreshToken("jane_doe", userId)).thenReturn("refresh");
        when(jwtTokenService.expiresInSeconds()).thenReturn(60L);

        LoginResponse response = fixture.service.authenticate("code");

        assertThat(response.accessToken()).isEqualTo("access");
        verify(oauthIdentityRepository).save(any(OAuthIdentityEntity.class));
        fixture.verifyServers();
    }

    @Test
    void authenticateShouldCreateUserForShortOrMissingLogin() {
        Fixture fixture = fixture();
        fixture.expectGitHub(null, 9);
        when(oauthIdentityRepository.findByProviderAndProviderSubject("github", "9")).thenReturn(Optional.empty());
        when(userAccountRepository.findByUsername("github_user")).thenReturn(Optional.empty());
        when(userAccountRepository.save(any(UserAccountEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtTokenService.generateToken(any(), any())).thenReturn("access");
        when(refreshTokenService.issueRefreshToken(any(), any())).thenReturn("refresh");
        when(jwtTokenService.expiresInSeconds()).thenReturn(60L);

        LoginResponse response = fixture.service.authenticate("code");

        assertThat(response.tokenType()).isEqualTo("Bearer");
        verify(userAccountRepository).save(any(UserAccountEntity.class));
        fixture.verifyServers();
    }

    @Test
    void authenticateShouldNormalizeShortAndLongLogins() {
        Fixture shortLogin = fixture();
        shortLogin.expectGitHub("ab", 11);
        when(oauthIdentityRepository.findByProviderAndProviderSubject("github", "11")).thenReturn(Optional.empty());
        when(userAccountRepository.findByUsername("gh_11")).thenReturn(Optional.empty());
        when(userAccountRepository.save(any(UserAccountEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtTokenService.generateToken(eq("gh_11"), any())).thenReturn("access");
        when(refreshTokenService.issueRefreshToken(eq("gh_11"), any())).thenReturn("refresh");
        when(jwtTokenService.expiresInSeconds()).thenReturn(60L);

        assertThat(shortLogin.service.authenticate("code").accessToken()).isEqualTo("access");
        shortLogin.verifyServers();

        Fixture longLogin = fixture();
        String login = "a".repeat(60);
        longLogin.expectGitHub(login, 12);
        when(oauthIdentityRepository.findByProviderAndProviderSubject("github", "12")).thenReturn(Optional.empty());
        when(userAccountRepository.findByUsername("a".repeat(50))).thenReturn(Optional.empty());
        when(jwtTokenService.generateToken(eq("a".repeat(50)), any())).thenReturn("access");
        when(refreshTokenService.issueRefreshToken(eq("a".repeat(50)), any())).thenReturn("refresh");

        assertThat(longLogin.service.authenticate("code").accessToken()).isEqualTo("access");
        longLogin.verifyServers();
    }

    private Fixture fixture() {
        RestClient.Builder oauthBuilder = RestClient.builder().baseUrl("https://github.com");
        RestClient.Builder apiBuilder = RestClient.builder().baseUrl("https://api.github.com");
        MockRestServiceServer oauthServer = MockRestServiceServer.bindTo(oauthBuilder).build();
        MockRestServiceServer apiServer = MockRestServiceServer.bindTo(apiBuilder).build();
        GitHubOAuthService service = new GitHubOAuthService(
                new GitHubOAuthProperties("client-id", "client-secret", "http://localhost/callback"),
                oauthIdentityRepository,
                userAccountRepository,
                jwtTokenService,
                refreshTokenService,
                oauthBuilder.build(),
                apiBuilder.build()
        );
        return new Fixture(service, oauthServer, apiServer);
    }

    private record Fixture(GitHubOAuthService service, MockRestServiceServer oauthServer, MockRestServiceServer apiServer) {
        void expectGitHub(String login, long id) {
            oauthServer.expect(requestTo("https://github.com/login/oauth/access_token"))
                    .andRespond(withSuccess("{\"access_token\":\"gh-token\"}", MediaType.APPLICATION_JSON));
            String loginJson = login == null ? "null" : "\"" + login + "\"";
            apiServer.expect(requestTo("https://api.github.com/user"))
                    .andRespond(withSuccess("{\"id\":" + id + ",\"login\":" + loginJson + "}", MediaType.APPLICATION_JSON));
        }

        void verifyServers() {
            oauthServer.verify();
            apiServer.verify();
        }
    }
}
