package com.bancofortaleza.authentication.security.token;

public record GeneratedToken(
    String value,
    String type,
    long expiresInSeconds
) {
}
