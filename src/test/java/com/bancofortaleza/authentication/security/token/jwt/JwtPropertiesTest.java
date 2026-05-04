package com.bancofortaleza.authentication.security.token.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

    @Test
    void expiresInSecondsDefaultsToOneHour() {
        JwtProperties properties = new JwtProperties();

        assertThat(properties.getExpiresInSeconds()).isEqualTo(3600);
    }

    @Test
    void settersUpdateConfiguredValues() {
        JwtProperties properties = new JwtProperties();

        properties.setSecret("12345678901234567890123456789012");
        properties.setExpiresInSeconds(900);

        assertThat(properties.getSecret()).isEqualTo("12345678901234567890123456789012");
        assertThat(properties.getExpiresInSeconds()).isEqualTo(900);
    }
}
