package com.bancofortaleza.authentication.security.token;

import java.time.Instant;

public record TokenClaims(
    String subject,
    String sessionId,
    Instant issuedAt,
    Instant expiresAt
) {
}
