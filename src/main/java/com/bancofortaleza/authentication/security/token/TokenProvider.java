package com.bancofortaleza.authentication.security.token;

public interface TokenProvider {

    GeneratedToken generate(String subject, String sessionId);

    TokenClaims validate(String bearerToken);
}
