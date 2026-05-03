package com.bancofortaleza.authentication.repository.authentication;

import com.bancofortaleza.authentication.repository.authentication.entity.UserEntity;
import com.bancofortaleza.authentication.repository.authentication.jpa.AuthenticationJpaRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AuthenticationRepository {

    private final AuthenticationJpaRepository authenticationJpaRepository;

    public Optional<UserEntity> getUserById(Integer id) {
        return authenticationJpaRepository.findById(id);
    }

    
}
