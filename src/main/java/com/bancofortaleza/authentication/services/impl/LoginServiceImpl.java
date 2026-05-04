package com.bancofortaleza.authentication.services.impl;

import com.bancofortaleza.authentication.domain.exceptions.ApiException;
import com.bancofortaleza.authentication.repository.authentication.entity.UserEntity;
import com.bancofortaleza.authentication.security.token.GeneratedToken;
import com.bancofortaleza.authentication.security.token.TokenProvider;
import com.bancofortaleza.authentication.services.LoginService;
import com.bancofortaleza.authentication.services.UserValidationService;
import com.bff.authentication.server.models.AuthenticationRequest;
import com.bff.authentication.server.models.AuthenticationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginServiceImpl implements LoginService {

    private final UserValidationService userValidationService;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;

    @Override
    @Transactional(readOnly = true)
    public AuthenticationResponse authenticateUser(String xSession, AuthenticationRequest authenticationRequest) {
        Integer userId = authenticationRequest.getIdUser();
        String password = authenticationRequest.getPassword();

        UserEntity user = userValidationService.getActiveUserOrThrow(
                userId,
                "Cannot authenticate an inactive user with id: " + userId
        );

        if (user.getUserType() != UserEntity.UserType.ADMIN) {
            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "USER_NOT_ADMIN",
                "Only admin users can authenticate"
            );
        }

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid authentication credentials"
            );
        }

        GeneratedToken token = tokenProvider.generate(userId.toString(), xSession);

        return new AuthenticationResponse()
            .idUser(userId)
            .accessToken(token.value())
            .tokenType(token.type())
            .expiresIn(Math.toIntExact(token.expiresInSeconds()));
    }
}
