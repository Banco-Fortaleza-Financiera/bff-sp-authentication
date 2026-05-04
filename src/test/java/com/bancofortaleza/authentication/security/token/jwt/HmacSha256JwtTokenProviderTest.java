package com.bancofortaleza.authentication.security.token.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bancofortaleza.authentication.security.token.GeneratedToken;
import com.bancofortaleza.authentication.security.token.TokenClaims;
import com.bancofortaleza.authentication.security.token.TokenValidationException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HmacSha256JwtTokenProviderTest {

    private static final String SECRET = "12345678901234567890123456789012";

    private JwtProperties jwtProperties;
    private HmacSha256JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties();
        jwtProperties.setSecret(SECRET);
        jwtProperties.setExpiresInSeconds(3600);
        tokenProvider = new HmacSha256JwtTokenProvider(new ObjectMapper(), jwtProperties);
    }

    @Test
    void generateCreatesBearerTokenWithConfiguredExpiration() {
        GeneratedToken token = tokenProvider.generate("10", "session-id");

        assertThat(token.type()).isEqualTo("Bearer");
        assertThat(token.expiresInSeconds()).isEqualTo(3600);
        assertThat(token.value()).contains(".");
    }

    @Test
    void validateReturnsClaimsForGeneratedTokenWithBearerPrefix() {
        GeneratedToken token = tokenProvider.generate("10", "session-id");

        TokenClaims claims = tokenProvider.validate("Bearer " + token.value());

        assertThat(claims.subject()).isEqualTo("10");
        assertThat(claims.sessionId()).isEqualTo("session-id");
        assertThat(claims.expiresAt()).isAfter(claims.issuedAt());
        assertThat(claims.expiresAt()).isAfter(Instant.now());
    }

    @Test
    void validateReturnsClaimsForGeneratedTokenWithoutBearerPrefix() {
        GeneratedToken token = tokenProvider.generate("10", "session-id");

        TokenClaims claims = tokenProvider.validate(token.value());

        assertThat(claims.subject()).isEqualTo("10");
        assertThat(claims.sessionId()).isEqualTo("session-id");
    }

    @Test
    void validateThrowsWhenTokenIsBlank() {
        assertThatThrownBy(() -> tokenProvider.validate(" "))
                .isInstanceOf(TokenValidationException.class)
                .hasMessage("Token is required");
    }

    @Test
    void validateThrowsWhenTokenFormatIsInvalid() {
        assertThatThrownBy(() -> tokenProvider.validate("invalid-token"))
                .isInstanceOf(TokenValidationException.class)
                .hasMessage("Invalid token format");
    }

    @Test
    void validateThrowsWhenSignatureIsInvalid() {
        GeneratedToken token = tokenProvider.generate("10", "session-id");
        String[] parts = token.value().split("\\.");
        String tamperedToken = parts[0] + "." + parts[1] + ".invalid-signature";

        assertThatThrownBy(() -> tokenProvider.validate(tamperedToken))
                .isInstanceOf(TokenValidationException.class)
                .hasMessage("Invalid token signature");
    }

    @Test
    void validateThrowsWhenPayloadIsNotBase64Json() {
        String unsignedToken = base64UrlEncode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}") + ".not-json";
        String token = unsignedToken + "." + sign(unsignedToken);

        assertThatThrownBy(() -> tokenProvider.validate(token))
                .isInstanceOf(TokenValidationException.class)
                .hasMessage("Invalid token payload");
    }

    @Test
    void validateThrowsWhenTokenIsExpired() {
        String token = signedToken(Map.of(
                "sub", "10",
                "sid", "session-id",
                "iat", Instant.now().minusSeconds(120).getEpochSecond(),
                "exp", Instant.now().minusSeconds(60).getEpochSecond()
        ));

        assertThatThrownBy(() -> tokenProvider.validate(token))
                .isInstanceOf(TokenValidationException.class)
                .hasMessage("Token has expired");
    }

    @Test
    void validateThrowsWhenRequiredStringClaimIsMissing() {
        String token = signedToken(Map.of(
                "sid", "session-id",
                "iat", Instant.now().getEpochSecond(),
                "exp", Instant.now().plusSeconds(60).getEpochSecond()
        ));

        assertThatThrownBy(() -> tokenProvider.validate(token))
                .isInstanceOf(TokenValidationException.class)
                .hasMessage("Missing token claim: sub");
    }

    @Test
    void validateThrowsWhenRequiredStringClaimIsBlank() {
        String token = signedToken(Map.of(
                "sub", "10",
                "sid", " ",
                "iat", Instant.now().getEpochSecond(),
                "exp", Instant.now().plusSeconds(60).getEpochSecond()
        ));

        assertThatThrownBy(() -> tokenProvider.validate(token))
                .isInstanceOf(TokenValidationException.class)
                .hasMessage("Missing token claim: sid");
    }

    @Test
    void validateThrowsWhenRequiredNumericClaimIsMissing() {
        String token = signedToken(Map.of(
                "sub", "10",
                "sid", "session-id",
                "exp", Instant.now().plusSeconds(60).getEpochSecond()
        ));

        assertThatThrownBy(() -> tokenProvider.validate(token))
                .isInstanceOf(TokenValidationException.class)
                .hasMessage("Missing token claim: iat");
    }

    @Test
    void generateThrowsWhenSecretIsTooShort() {
        jwtProperties.setSecret("short");

        assertThatThrownBy(() -> tokenProvider.generate("10", "session-id"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("security.jwt.secret must contain at least 32 characters");
    }

    @Test
    void validateThrowsWhenSecretIsNull() {
        jwtProperties.setSecret(null);

        assertThatThrownBy(() -> tokenProvider.validate("token"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("security.jwt.secret must contain at least 32 characters");
    }

    private String signedToken(Map<String, Object> payload) {
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", "HS256");
        header.put("typ", "JWT");
        String unsignedToken = base64UrlEncodeJson(header) + "." + base64UrlEncodeJson(payload);
        return unsignedToken + "." + sign(unsignedToken);
    }

    private String base64UrlEncodeJson(Map<String, Object> value) {
        try {
            return base64UrlEncode(new ObjectMapper().writeValueAsString(value));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String base64UrlEncode(String value) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
