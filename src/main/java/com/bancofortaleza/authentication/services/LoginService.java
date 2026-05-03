package com.bancofortaleza.authentication.services;

import com.bff.authentication.server.models.AuthenticationRequest;
import com.bff.authentication.server.models.AuthenticationResponse;

public interface LoginService {

   AuthenticationResponse authenticateUser(String xSession,AuthenticationRequest authenticationRequest);
}
