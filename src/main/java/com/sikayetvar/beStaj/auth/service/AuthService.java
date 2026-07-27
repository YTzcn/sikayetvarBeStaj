package com.sikayetvar.beStaj.auth.service;

import com.sikayetvar.beStaj.auth.dto.LoginRequest;
import com.sikayetvar.beStaj.auth.dto.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}
