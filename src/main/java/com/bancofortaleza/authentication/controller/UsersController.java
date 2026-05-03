package com.bancofortaleza.authentication.controller;

import com.bancofortaleza.authentication.services.LoginService;
import com.bff.authentication.server.SupportApi;
import com.bff.authentication.server.models.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequiredArgsConstructor
public class UsersController implements SupportApi {

    private final LoginService loginService;

    @Override
    public ResponseEntity<AuthenticationResponse> authenticateUser(
        String xDeviceIp,
        String xSession,
        AuthenticationRequest authenticationRequest
    ) {
        return ResponseEntity.ok(loginService.authenticateUser(xSession, authenticationRequest));
    }

    @Override
    public ResponseEntity<Void> logoutUser(String xDeviceIp, String xSession) {
        return SupportApi.super.logoutUser(xDeviceIp, xSession);
    }
}
