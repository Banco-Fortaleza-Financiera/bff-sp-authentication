package com.bancofortaleza.authentication.handler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.bancofortaleza.authentication.domain.exceptions.ApiException;
import com.bancofortaleza.authentication.domain.model.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", "/support/authentication");
    }

    @Test
    void handleApiExceptionUsesExceptionStatusCodeAndMessage() {
        ApiException exception = new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid token");

        ResponseEntity<ErrorResponse> response = handler.handleApiException(exception, request);

        assertError(response, HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid token");
    }

    @Test
    void handleValidationReturnsFieldErrorsWithPublicHeaderNames() throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "xSession", "must not be blank"));
        bindingResult.addError(new FieldError("request", "name", "must not be blank"));
        MethodParameter methodParameter = new MethodParameter(
                SampleController.class.getDeclaredMethod("sample", String.class),
                0
        );
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request validation failed");
        assertThat(response.getBody().details())
                .containsExactly(
                        new ErrorResponse.FieldError("x-session", "must not be blank"),
                        new ErrorResponse.FieldError("name", "must not be blank")
                );
    }

    @Test
    void handleConstraintViolationReturnsSanitizedFieldNames() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("validateToken.xDeviceIp");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must be valid");
        ConstraintViolationException exception = new ConstraintViolationException(Set.of(violation));

        ResponseEntity<ErrorResponse> response = handler.handleConstraintViolation(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request validation failed");
        assertThat(response.getBody().details())
                .containsExactly(new ErrorResponse.FieldError("x-device-ip", "must be valid"));
    }

    @Test
    void handleBadRequestReturnsInvalidRequestForUnreadableMessage() {
        ResponseEntity<ErrorResponse> response = handler.handleBadRequest(
                new HttpMessageNotReadableException("bad"),
                request
        );

        assertError(response, HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Invalid request");
    }

    @Test
    void handleBadRequestReturnsInvalidRequestForTypeMismatch() {
        ResponseEntity<ErrorResponse> response = handler.handleBadRequest(
                new MethodArgumentTypeMismatchException("abc", Integer.class, "idUser", null, new NumberFormatException()),
                request
        );

        assertError(response, HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Invalid request");
    }

    @Test
    void handleMissingRequestParameterIncludesParameterDetail() {
        MissingServletRequestParameterException exception = new MissingServletRequestParameterException("id", "Integer");

        ResponseEntity<ErrorResponse> response = handler.handleMissingRequestParameter(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST, "MISSING_REQUIRED_PARAMETER", "Required parameter 'id' is missing");
        assertThat(response.getBody().details())
                .containsExactly(new ErrorResponse.FieldError("id", "Parameter is required"));
    }

    @Test
    void handleMissingRequestHeaderIncludesHeaderDetail() {
        MissingRequestHeaderException exception = new MissingRequestHeaderException("x-session", mock(MethodParameter.class));

        ResponseEntity<ErrorResponse> response = handler.handleMissingRequestHeader(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST, "MISSING_REQUIRED_HEADER", "Required header 'x-session' is missing");
        assertThat(response.getBody().details())
                .containsExactly(new ErrorResponse.FieldError("x-session", "Header is required"));
    }

    @Test
    void handleNotFoundReturnsResourceNotFound() {
        ResponseEntity<ErrorResponse> response = handler.handleNotFound(new RuntimeException("missing"), request);

        assertError(response, HttpStatus.NOT_FOUND, "NOT_FOUND", "Resource not found");
    }

    @Test
    void handleMethodNotAllowedReturnsMethodNotAllowed() {
        HttpRequestMethodNotSupportedException exception = new HttpRequestMethodNotSupportedException("PATCH");

        ResponseEntity<ErrorResponse> response = handler.handleMethodNotAllowed(exception, request);

        assertError(response, HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "Method not allowed");
    }

    @Test
    void handleUnexpectedReturnsInternalServerError() {
        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(new RuntimeException("boom"), request);

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "Unexpected error");
    }

    private void assertError(
            ResponseEntity<ErrorResponse> response,
            HttpStatus status,
            String code,
            String message
    ) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(status.value());
        assertThat(response.getBody().error()).isEqualTo(status.getReasonPhrase());
        assertThat(response.getBody().code()).isEqualTo(code);
        assertThat(response.getBody().message()).isEqualTo(message);
        assertThat(response.getBody().path()).isEqualTo("/support/authentication");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    private static class SampleController {

        @SuppressWarnings("unused")
        void sample(String body) {
        }
    }
}
