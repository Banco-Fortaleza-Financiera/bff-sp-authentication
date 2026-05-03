package com.bancofortaleza.authentication.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.bancofortaleza.authentication.domain.exceptions.ApiException;
import com.bancofortaleza.authentication.repository.authentication.AuthenticationRepository;
import com.bancofortaleza.authentication.repository.authentication.entity.UserEntity;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class UserValidationServiceTest {

    @Mock
    private AuthenticationRepository authenticationRepository;

    @InjectMocks
    private UserValidationService userValidationService;

    @Test
    void getUserOrThrowReturnsUserWhenExists() {
        UserEntity user = new UserEntity();
        user.setId(1);
        when(authenticationRepository.getUserById(1)).thenReturn(Optional.of(user));

        UserEntity result = userValidationService.getUserOrThrow(1);

        assertThat(result).isSameAs(user);
    }

    @Test
    void getUserOrThrowThrowsNotFoundWhenUserDoesNotExist() {
        when(authenticationRepository.getUserById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userValidationService.getUserOrThrow(99))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(apiException.getCode()).isEqualTo("USER_NOT_FOUND");
                    assertThat(apiException.getMessage()).isEqualTo("User not found with id: 99");
                });
    }

    @Test
    void getActiveUserOrThrowReturnsActiveUser() {
        UserEntity user = new UserEntity();
        user.setStatus(UserEntity.Status.ACTIVE);
        when(authenticationRepository.getUserById(5)).thenReturn(Optional.of(user));

        UserEntity result = userValidationService.getActiveUserOrThrow(5, "inactive");

        assertThat(result).isSameAs(user);
    }

    @Test
    void getActiveUserOrThrowThrowsBadRequestWhenUserIsInactive() {
        UserEntity user = new UserEntity();
        user.setStatus(UserEntity.Status.INACTIVE);
        when(authenticationRepository.getUserById(5)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userValidationService.getActiveUserOrThrow(5, "inactive user"))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiException.getCode()).isEqualTo("USER_INACTIVE");
                    assertThat(apiException.getMessage()).isEqualTo("inactive user");
                });
    }
}
