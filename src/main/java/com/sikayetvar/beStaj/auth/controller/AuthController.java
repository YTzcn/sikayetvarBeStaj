package com.sikayetvar.beStaj.auth.controller;

import com.sikayetvar.beStaj.auth.dto.LoginRequest;
import com.sikayetvar.beStaj.auth.dto.LoginResponse;
import com.sikayetvar.beStaj.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Kullanıcı adı/şifre ile giriş yapıp JWT token üreten endpoint'i dışarıya açar.
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Validated
public class AuthController {

    private final AuthService authService;

    /**
     * Kullanıcı adı ve şifre ile giriş yapar, başarılıysa JWT token döner.
     *
     * @param request Giriş bilgileri
     * @return JWT token
     */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {

        return authService.login(request);
    }
}
