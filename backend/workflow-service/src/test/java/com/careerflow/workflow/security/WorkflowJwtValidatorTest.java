package com.careerflow.workflow.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkflowJwtValidatorTest {

    private static final String SECRET = "change-me-change-me-change-me-change-me";

    @Test
    void validateAndExtractUserIdReadsClaim() throws Exception {
        UUID userId = UUID.randomUUID();
        String token = token(SECRET, userId.toString());

        assertThat(new WorkflowJwtValidator(SECRET).validateAndExtractUserId(token)).isEqualTo(userId);
    }

    @Test
    void validateRejectsMissingClaimAndBadToken() throws Exception {
        WorkflowJwtValidator validator = new WorkflowJwtValidator(SECRET);

        assertThatThrownBy(() -> validator.validateAndExtractUserId(token(SECRET, " ")))
                .isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> validator.validateAndExtractUserId("not-a-jwt"))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("Invalid access token");
        assertThatThrownBy(() -> validator.validateAndExtractUserId(tokenWithoutUserId()))
                .isInstanceOf(JwtException.class);
    }

    private static String tokenWithoutUserId() throws Exception {
        SignedJWT jwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder()
                        .expirationTime(Date.from(Instant.now().plusSeconds(600)))
                        .build()
        );
        jwt.sign(new MACSigner(SECRET.getBytes()));
        return jwt.serialize();
    }

    private static String token(String secret, String userId) throws Exception {
        SignedJWT jwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder()
                        .claim("userId", userId)
                        .expirationTime(Date.from(Instant.now().plusSeconds(600)))
                        .build()
        );
        jwt.sign(new MACSigner(secret.getBytes()));
        return jwt.serialize();
    }
}
