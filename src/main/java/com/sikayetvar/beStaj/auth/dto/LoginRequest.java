package com.sikayetvar.beStaj.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Giriş isteğini temsil eder.
 *
 * @param username kullanıcı adı
 * @param password şifre
 */
public record LoginRequest(
        @NotBlank(message = "Kullanıcı adı boş olamaz.")
        String username,

        @NotBlank(message = "Şifre boş olamaz.")
        String password
) {
}
