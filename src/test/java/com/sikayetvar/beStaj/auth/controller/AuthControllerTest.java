package com.sikayetvar.beStaj.auth.controller;

import com.sikayetvar.beStaj.auth.dto.LoginRequest;
import com.sikayetvar.beStaj.auth.dto.LoginResponse;
import com.sikayetvar.beStaj.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController(authService);
    }

    @Test
    void login_delegatesToServiceAndReturnsResponse() {
        LoginRequest request = new LoginRequest("admin", "admin123");
        LoginResponse expected = new LoginResponse("jwt-token");
        when(authService.login(request)).thenReturn(expected);

        LoginResponse actual = controller.login(request);

        assertThat(actual).isEqualTo(expected);
    }
}
