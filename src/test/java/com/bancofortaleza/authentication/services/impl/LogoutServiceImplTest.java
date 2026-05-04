package com.bancofortaleza.authentication.services.impl;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

class LogoutServiceImplTest {

    private final LogoutServiceImpl logoutService = new LogoutServiceImpl();

    @Test
    void logoutUserCompletesWithoutError() {
        assertThatCode(() -> logoutService.logoutUser("user", "password"))
                .doesNotThrowAnyException();
    }
}
