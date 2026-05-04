package com.bancofortaleza.authentication.security.token.jwt;

import com.bancofortaleza.authentication.security.token.GeneratedToken;
import com.bancofortaleza.authentication.security.token.TokenClaims;
import com.bancofortaleza.authentication.security.token.TokenProvider;
import com.bancofortaleza.authentication.security.token.TokenValidationException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class HmacSha256JwtTokenProvider implements TokenProvider {

    private static final String TOKEN_TYPE = "Bearer";
    private static final String ALGORITHM = "HmacSHA256";
    private static final String JWT_ALGORITHM = "HS256";

    private final ObjectMapper objectMapper;
    private final JwtProperties jwtProperties;

    public HmacSha256JwtTokenProvider(ObjectMapper objectMapper, JwtProperties jwtProperties) {
        this.objectMapper = objectMapper;
        this.jwtProperties = jwtProperties;
    }

    @Override
    public GeneratedToken generate(String subject, String sessionId) {
        validateSecret();

        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(jwtProperties.getExpiresInSeconds());

        String header = encodeJson(Map.of(
            "alg", JWT_ALGORITHM,
            "typ", "JWT"
        ));

        String payload = encodeJson(Map.of(
            "sub", subject,
            "sid", sessionId,
            "iat", issuedAt.getEpochSecond(),
            "exp", expiresAt.getEpochSecond()
        ));

        String unsignedToken = header + "." + payload;
        String signature = sign(unsignedToken);

        return new GeneratedToken(
            unsignedToken + "." + signature,
            TOKEN_TYPE,
            jwtProperties.getExpiresInSeconds()
        );
    }

    @Override
    public TokenClaims validate(String bearerToken) {
        validateSecret();

        String token = normalizeBearerToken(bearerToken);
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new TokenValidationException("Invalid token format");
        }

        String unsignedToken = parts[0] + "." + parts[1];
        String expectedSignature = sign(unsignedToken);
        if (!MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8), parts[2].getBytes(StandardCharsets.UTF_8))) {
            throw new TokenValidationException("Invalid token signature");
        }

        Map<String, Object> payload = decodeJson(parts[1]);
        Instant expiresAt = Instant.ofEpochSecond(getLong(payload, "exp"));
        if (!expiresAt.isAfter(Instant.now())) {
            throw new TokenValidationException("Token has expired");
        }

        return new TokenClaims(
            getString(payload, "sub"),
            getString(payload, "sid"),
            Instant.ofEpochSecond(getLong(payload, "iat")),
            expiresAt
        );
    }

    private String normalizeBearerToken(String bearerToken) {
        if (bearerToken == null || bearerToken.isBlank()) {
            throw new TokenValidationException("Token is required");
        }
        if (bearerToken.regionMatches(true, 0, TOKEN_TYPE + " ", 0, TOKEN_TYPE.length() + 1)) {
            return bearerToken.substring(TOKEN_TYPE.length() + 1).trim();
        }
        return bearerToken.trim();
    }

    private String encodeJson(Map<String, Object> value) {
        try {
            return base64UrlEncode(objectMapper.writeValueAsBytes(value));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to encode JWT content", exception);
        }
    }

    private Map<String, Object> decodeJson(String value) {
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(value);
            return objectMapper.readValue(decoded, new TypeReference<LinkedHashMap<String, Object>>() {});
        } catch (IllegalArgumentException | IOException exception) {
            throw new TokenValidationException("Invalid token payload");
        }
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return base64UrlEncode(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to sign JWT", exception);
        }
    }

    private String base64UrlEncode(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String getString(Map<String, Object> payload, String claim) {
        Object value = payload.get(claim);
        if (value instanceof String stringValue && !stringValue.isBlank()) {
            return stringValue;
        }
        throw new TokenValidationException("Missing token claim: " + claim);
    }

    private long getLong(Map<String, Object> payload, String claim) {
        Object value = payload.get(claim);
        if (value instanceof Number numberValue) {
            return numberValue.longValue();
        }
        throw new TokenValidationException("Missing token claim: " + claim);
    }

    private void validateSecret() {
        if (jwtProperties.getSecret() == null || jwtProperties.getSecret().length() < 32) {
            throw new IllegalStateException("security.jwt.secret must contain at least 32 characters");
        }
    }
}
