package com.bancofortaleza.authentication.services.impl;

import com.bancofortaleza.authentication.domain.exceptions.ApiException;
import com.bancofortaleza.authentication.security.token.TokenClaims;
import com.bancofortaleza.authentication.security.token.TokenProvider;
import com.bancofortaleza.authentication.security.token.TokenValidationException;
import com.bancofortaleza.authentication.services.TokenValidationService;
import com.bff.authentication.server.models.TokenValidationRequest;
import com.bff.authentication.server.models.TokenValidationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class TokenValidationServiceImpl implements TokenValidationService {

    private static final String BEARER_TOKEN_TYPE = "Bearer";

    private final TokenProvider tokenProvider;

    @Override
    @Transactional(readOnly = true)
    public TokenValidationResponse validateToken(String xSession, TokenValidationRequest tokenValidationRequest) {
        if (!BEARER_TOKEN_TYPE.equalsIgnoreCase(tokenValidationRequest.getTokenType())) {
            throw invalidTokenException();
        }

        try {
            TokenClaims tokenClaims = tokenProvider.validate(
                    tokenValidationRequest.getTokenType() + " " + tokenValidationRequest.getAccessToken()
            );

            if (!xSession.equals(tokenClaims.sessionId())) {
                throw invalidTokenException();
            }

            return new TokenValidationResponse()
                    .valid(true)
                    .idUser(parseUserId(tokenClaims.subject()))
                    .xSession(tokenClaims.sessionId())
                    .expiresAt(OffsetDateTime.ofInstant(tokenClaims.expiresAt(), ZoneOffset.UTC));
        } catch (TokenValidationException exception) {
            throw invalidTokenException();
        }
    }

    private Integer parseUserId(String subject) {
        try {
            return Integer.valueOf(subject);
        } catch (NumberFormatException exception) {
            throw invalidTokenException();
        }
    }

    private ApiException invalidTokenException() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_TOKEN",
                "Invalid or expired access token"
        );
    }
}
