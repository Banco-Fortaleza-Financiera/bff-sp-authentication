package com.bancofortaleza.authentication.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class AppLoggerTest {

    @AfterEach
    void tearDown() {
        AppLogger.clearContext();
    }

    @Test
    void putContextStoresNonBlankValuesOnly() {
        AppLogger.putContext(AppLogger.REQUEST_ID, "request-123");
        AppLogger.putContext(AppLogger.METHOD, " ");
        AppLogger.putContext(AppLogger.PATH, null);

        assertThat(AppLogger.getContext(AppLogger.REQUEST_ID)).isEqualTo("request-123");
        assertThat(AppLogger.getContext(AppLogger.METHOD)).isNull();
        assertThat(AppLogger.getContext(AppLogger.PATH)).isNull();
    }

    @Test
    void putContextStoresValuesFromMapAndRemoveContextDeletesOneKey() {
        AppLogger.putContext(Map.of(
                AppLogger.REQUEST_ID, "request-123",
                AppLogger.DEVICE_IP, "127.0.0.1"
        ));

        AppLogger.removeContext(AppLogger.REQUEST_ID);

        assertThat(AppLogger.getContext(AppLogger.REQUEST_ID)).isNull();
        assertThat(AppLogger.getContext(AppLogger.DEVICE_IP)).isEqualTo("127.0.0.1");
    }

    @Test
    void logMethodsCanBeCalledWithoutChangingContext() {
        AppLogger.trace(AppLoggerTest.class, "trace {}", "message");
        AppLogger.debug(AppLoggerTest.class, "debug {}", "message");
        AppLogger.info(AppLoggerTest.class, "info {}", "message");
        AppLogger.warn(AppLoggerTest.class, "warn {}", "message");
        AppLogger.warn(AppLoggerTest.class, "warn throwable", new RuntimeException("warning"));
        AppLogger.error(AppLoggerTest.class, "error {}", "message");
        AppLogger.error(AppLoggerTest.class, "error throwable", new RuntimeException("error"));
        AppLogger.requestStarted(AppLoggerTest.class, "GET", "/path");
        AppLogger.requestCompleted(AppLoggerTest.class, "GET", "/path", 200, 10);
        AppLogger.requestFailed(AppLoggerTest.class, "GET", "/path", 10, new RuntimeException("failure"));

        assertThat(AppLogger.getContext(AppLogger.REQUEST_ID)).isNull();
    }
}
