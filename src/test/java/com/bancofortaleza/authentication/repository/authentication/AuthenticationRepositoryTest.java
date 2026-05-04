package com.bancofortaleza.authentication.repository.authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bancofortaleza.authentication.repository.authentication.entity.UserEntity;
import com.bancofortaleza.authentication.repository.authentication.jpa.AuthenticationJpaRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthenticationRepositoryTest {

    @Mock
    private AuthenticationJpaRepository authenticationJpaRepository;

    @InjectMocks
    private AuthenticationRepository authenticationRepository;

    @Test
    void getUserByIdDelegatesToJpaRepository() {
        UserEntity user = new UserEntity();
        when(authenticationJpaRepository.findById(10)).thenReturn(Optional.of(user));

        Optional<UserEntity> result = authenticationRepository.getUserById(10);

        assertThat(result).containsSame(user);
        verify(authenticationJpaRepository).findById(10);
    }
}
