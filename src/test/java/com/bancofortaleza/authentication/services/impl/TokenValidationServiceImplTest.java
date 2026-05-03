package com.bancofortaleza.authentication.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.bancofortaleza.authentication.domain.exceptions.ApiException;
import com.bancofortaleza.authentication.security.token.TokenClaims;
import com.bancofortaleza.authentication.security.token.TokenProvider;
import com.bancofortaleza.authentication.security.token.TokenValidationException;
import com.bff.authentication.server.models.TokenValidationRequest;
import com.bff.authentication.server.models.TokenValidationResponse;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class TokenValidationServiceImplTest {

    @Mock
    private TokenProvider tokenProvider;

    @InjectMocks
    private TokenValidationServiceImpl tokenValidationService;

    @Test
    void validateTokenReturnsValidResponseWhenTokenAndSessionMatch() {
        Instant issuedAt = Instant.parse("2026-05-03T10:00:00Z");
        Instant expiresAt = Instant.parse("2026-05-03T11:00:00Z");
        TokenValidationRequest request = new TokenValidationRequest()
                .tokenType("Bearer")
                .accessToken("access-token");

        when(tokenProvider.validate("Bearer access-token"))
                .thenReturn(new TokenClaims("42", "session-123", issuedAt, expiresAt));

        TokenValidationResponse response = tokenValidationService.validateToken("session-123", request);

        assertThat(response.getValid()).isTrue();
        assertThat(response.getIdUser()).isEqualTo(42);
        assertThat(response.getxSession()).isEqualTo("session-123");
        assertThat(response.getExpiresAt()).isEqualTo(OffsetDateTime.ofInstant(expiresAt, ZoneOffset.UTC));
    }

    @Test
    void validateTokenAcceptsBearerTokenTypeIgnoringCase() {
        TokenValidationRequest request = new TokenValidationRequest()
                .tokenType("bearer")
                .accessToken("access-token");

        when(tokenProvider.validate("bearer access-token"))
                .thenReturn(new TokenClaims("7", "session-123", Instant.now(), Instant.now().plusSeconds(60)));

        TokenValidationResponse response = tokenValidationService.validateToken("session-123", request);

        assertThat(response.getIdUser()).isEqualTo(7);
        verify(tokenProvider).validate("bearer access-token");
    }

    @Test
    void validateTokenThrowsUnauthorizedWhenTokenTypeIsNotBearer() {
        TokenValidationRequest request = new TokenValidationRequest()
                .tokenType("Basic")
                .accessToken("access-token");

        assertInvalidToken(() -> tokenValidationService.validateToken("session-123", request));
        verifyNoInteractions(tokenProvider);
    }

    @Test
    void validateTokenThrowsUnauthorizedWhenProviderRejectsToken() {
        TokenValidationRequest request = new TokenValidationRequest()
                .tokenType("Bearer")
                .accessToken("access-token");
        when(tokenProvider.validate("Bearer access-token")).thenThrow(new TokenValidationException("expired"));

        assertInvalidToken(() -> tokenValidationService.validateToken("session-123", request));
    }

    @Test
    void validateTokenThrowsUnauthorizedWhenSessionDoesNotMatch() {
        TokenValidationRequest request = new TokenValidationRequest()
                .tokenType("Bearer")
                .accessToken("access-token");
        when(tokenProvider.validate("Bearer access-token"))
                .thenReturn(new TokenClaims("42", "other-session", Instant.now(), Instant.now().plusSeconds(60)));

        assertInvalidToken(() -> tokenValidationService.validateToken("session-123", request));
    }

    @Test
    void validateTokenThrowsUnauthorizedWhenSubjectIsNotNumeric() {
        TokenValidationRequest request = new TokenValidationRequest()
                .tokenType("Bearer")
                .accessToken("access-token");
        when(tokenProvider.validate("Bearer access-token"))
                .thenReturn(new TokenClaims("not-a-number", "session-123", Instant.now(), Instant.now().plusSeconds(60)));

        assertInvalidToken(() -> tokenValidationService.validateToken("session-123", request));
    }

    private void assertInvalidToken(ThrowingCallable callable) {
        assertThatThrownBy(callable::call)
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(apiException.getCode()).isEqualTo("INVALID_TOKEN");
                    assertThat(apiException.getMessage()).isEqualTo("Invalid or expired access token");
                });
    }

    @FunctionalInterface
    private interface ThrowingCallable {
        void call();
    }
}
