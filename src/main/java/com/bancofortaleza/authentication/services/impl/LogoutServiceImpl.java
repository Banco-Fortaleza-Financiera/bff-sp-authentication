package com.bancofortaleza.authentication.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.bancofortaleza.authentication.services.LogoutService;

@Service
@RequiredArgsConstructor
public class LogoutServiceImpl implements LogoutService {

    @Override
    public void logoutUser(String username, String password) {

    }
}
