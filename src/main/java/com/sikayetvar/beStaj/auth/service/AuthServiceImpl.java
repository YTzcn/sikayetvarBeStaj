package com.sikayetvar.beStaj.auth.service;

import com.sikayetvar.beStaj.auth.dto.LoginRequest;
import com.sikayetvar.beStaj.auth.dto.LoginResponse;
import com.sikayetvar.beStaj.auth.security.CustomUserDetailsService;
import com.sikayetvar.beStaj.auth.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    /**
     * Verilen kullanıcı adı/şifreyi doğrular ve başarılıysa bir JWT üretir.
     *
     * @param request Giriş yapılacak kullanıcı adı ve şifre
     * @return Üretilen JWT'yi içeren yanıt
     */
    @Override
    public LoginResponse login(LoginRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.username());
        String token = jwtService.generateToken(userDetails);

        return new LoginResponse(token);
    }
}
