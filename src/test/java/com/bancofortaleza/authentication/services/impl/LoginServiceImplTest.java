package com.bancofortaleza.authentication.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bancofortaleza.authentication.domain.exceptions.ApiException;
import com.bancofortaleza.authentication.repository.authentication.entity.UserEntity;
import com.bancofortaleza.authentication.security.token.GeneratedToken;
import com.bancofortaleza.authentication.security.token.TokenProvider;
import com.bancofortaleza.authentication.services.UserValidationService;
import com.bff.authentication.server.models.AuthenticationRequest;
import com.bff.authentication.server.models.AuthenticationResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class LoginServiceImplTest {

    @Mock
    private UserValidationService userValidationService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenProvider tokenProvider;

    @InjectMocks
    private LoginServiceImpl loginService;

    @Test
    void authenticateUserReturnsTokenWhenCredentialsAreValid() {
        String xSession = "7f2c1a54-4cf0-4d8c-9b18-2a6a57e7f7f3";
        AuthenticationRequest request = new AuthenticationRequest()
                .idUser(10)
                .password("Str0ngP@ssword");
        UserEntity user = new UserEntity();
        user.setId(10);
        user.setPassword("hashed-password");
        user.setUserType(UserEntity.UserType.ADMIN);

        when(userValidationService.getActiveUserOrThrow(10, "Cannot authenticate an inactive user with id: 10"))
                .thenReturn(user);
        when(passwordEncoder.matches("Str0ngP@ssword", "hashed-password")).thenReturn(true);
        when(tokenProvider.generate("10", xSession)).thenReturn(new GeneratedToken("jwt-token", "Bearer", 3600));

        AuthenticationResponse response = loginService.authenticateUser(xSession, request);

        assertThat(response.getIdUser()).isEqualTo(10);
        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(3600);
    }

    @Test
    void authenticateUserThrowsUnauthorizedWhenPasswordDoesNotMatch() {
        AuthenticationRequest request = new AuthenticationRequest()
                .idUser(20)
                .password("wrong-password");
        UserEntity user = new UserEntity();
        user.setPassword("hashed-password");
        user.setUserType(UserEntity.UserType.ADMIN);

        when(userValidationService.getActiveUserOrThrow(20, "Cannot authenticate an inactive user with id: 20"))
                .thenReturn(user);
        when(passwordEncoder.matches("wrong-password", "hashed-password")).thenReturn(false);

        assertThatThrownBy(() -> loginService.authenticateUser("session-id", request))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(apiException.getCode()).isEqualTo("INVALID_CREDENTIALS");
                    assertThat(apiException.getMessage()).isEqualTo("Invalid authentication credentials");
                });

        verify(tokenProvider, never()).generate("20", "session-id");
    }

    @Test
    void authenticateUserThrowsForbiddenWhenUserIsNotAdmin() {
        AuthenticationRequest request = new AuthenticationRequest()
                .idUser(30)
                .password("Str0ngP@ssword");
        UserEntity user = new UserEntity();
        user.setPassword("hashed-password");
        user.setUserType(UserEntity.UserType.NORMAL);

        when(userValidationService.getActiveUserOrThrow(30, "Cannot authenticate an inactive user with id: 30"))
                .thenReturn(user);

        assertThatThrownBy(() -> loginService.authenticateUser("session-id", request))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(apiException.getCode()).isEqualTo("USER_NOT_ADMIN");
                    assertThat(apiException.getMessage()).isEqualTo("Only admin users can authenticate");
                });

        verify(passwordEncoder, never()).matches("Str0ngP@ssword", "hashed-password");
        verify(tokenProvider, never()).generate("30", "session-id");
    }

    @Test
    void authenticateUserReturnsTokenWhenStoredPasswordIsBcryptHash() {
        LoginServiceImpl service = new LoginServiceImpl(
                userValidationService,
                new BCryptPasswordEncoder(12),
                tokenProvider
        );
        AuthenticationRequest request = new AuthenticationRequest()
                .idUser(10000)
                .password("Str0ngP@ssword");
        UserEntity user = new UserEntity();
        user.setId(10000);
        user.setPassword("$2a$12$gandYZZXudUPuowsYTPW2uCuzGawnf5UX1QPys/ThbQXb7ya7hePK");
        user.setUserType(UserEntity.UserType.ADMIN);

        when(userValidationService.getActiveUserOrThrow(10000, "Cannot authenticate an inactive user with id: 10000"))
                .thenReturn(user);
        when(tokenProvider.generate("10000", "session-id")).thenReturn(new GeneratedToken("jwt-token", "Bearer", 3600));

        AuthenticationResponse response = service.authenticateUser("session-id", request);

        assertThat(response.getIdUser()).isEqualTo(10000);
        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
    }
}
