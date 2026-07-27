package com.sikayetvar.beStaj.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT üretimi ve doğrulaması için gerekli yapılandırma değerlerini taşır.
 * Değerler application.properties üzerinden "jwt." ön ekiyle okunur.
 *
 * @param secret       token imzalamak için kullanılan gizli anahtar
 * @param expirationMs token'ın geçerlilik süresi (milisaniye)
 */
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(String secret, long expirationMs) {
}
