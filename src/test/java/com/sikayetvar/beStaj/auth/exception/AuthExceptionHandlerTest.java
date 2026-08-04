package com.sikayetvar.beStaj.auth.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;

class AuthExceptionHandlerTest {

    private final AuthExceptionHandler handler = new AuthExceptionHandler();

    @Test
    void handleBadCredentialsException_returnsUnauthorized() {
        ProblemDetail problemDetail = handler.handleBadCredentialsException(new BadCredentialsException("bad"));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(problemDetail.getDetail()).isEqualTo("Kullanıcı adı veya şifre hatalı.");
    }
}
