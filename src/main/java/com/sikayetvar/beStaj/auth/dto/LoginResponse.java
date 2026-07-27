package com.sikayetvar.beStaj.auth.dto;

/**
 * Başarılı girişte üretilen JWT token'ı taşır.
 *
 * @param token JWT erişim token'ı
 */
public record LoginResponse(String token) {
}
