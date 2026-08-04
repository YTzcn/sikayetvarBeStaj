package com.sikayetvar.beStaj.auth.service;

import com.sikayetvar.beStaj.auth.dto.LoginRequest;
import com.sikayetvar.beStaj.auth.dto.LoginResponse;

public interface AuthService {

    /**
     * Verilen kullanıcı adı/şifreyi doğrular ve başarılıysa bir JWT üretir.
     *
     * @param request Giriş yapılacak kullanıcı adı ve şifre
     * @return Üretilen JWT'yi içeren yanıt
     */
    LoginResponse login(LoginRequest request);
}
