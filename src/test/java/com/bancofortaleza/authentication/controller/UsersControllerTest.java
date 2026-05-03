package com.bancofortaleza.authentication.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bancofortaleza.authentication.services.LoginService;
import com.bancofortaleza.authentication.services.TokenValidationService;
import com.bff.authentication.server.models.AuthenticationRequest;
import com.bff.authentication.server.models.AuthenticationResponse;
import com.bff.authentication.server.models.TokenValidationRequest;
import com.bff.authentication.server.models.TokenValidationResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class UsersControllerTest {

    @Mock
    private LoginService loginService;

    @Mock
    private TokenValidationService tokenValidationService;

    @InjectMocks
    private UsersController usersController;

    @Test
    void authenticateUserReturnsOkResponseFromService() {
        AuthenticationRequest request = new AuthenticationRequest().idUser(1).password("password123");
        AuthenticationResponse serviceResponse = new AuthenticationResponse()
                .idUser(1)
                .accessToken("token")
                .tokenType("Bearer")
                .expiresIn(3600);
        when(loginService.authenticateUser("session-id", request)).thenReturn(serviceResponse);

        ResponseEntity<AuthenticationResponse> response = usersController.authenticateUser(
                "127.0.0.1",
                "session-id",
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(serviceResponse);
        verify(loginService).authenticateUser("session-id", request);
    }

    @Test
    void validateTokenReturnsOkResponseFromService() {
        TokenValidationRequest request = new TokenValidationRequest().tokenType("Bearer").accessToken("token");
        TokenValidationResponse serviceResponse = new TokenValidationResponse().valid(true).idUser(1);
        when(tokenValidationService.validateToken("session-id", request)).thenReturn(serviceResponse);

        ResponseEntity<TokenValidationResponse> response = usersController.validateToken(
                "127.0.0.1",
                "session-id",
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(serviceResponse);
        verify(tokenValidationService).validateToken("session-id", request);
    }
}
