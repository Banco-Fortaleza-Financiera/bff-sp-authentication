package com.bancofortaleza.authentication.services;

import com.bff.authentication.server.models.TokenValidationRequest;
import com.bff.authentication.server.models.TokenValidationResponse;

public interface TokenValidationService {

    TokenValidationResponse validateToken(String xSession, TokenValidationRequest tokenValidationRequest);
}
