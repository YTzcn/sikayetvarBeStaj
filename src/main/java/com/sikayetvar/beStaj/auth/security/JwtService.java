package com.sikayetvar.beStaj.auth.security;

import com.sikayetvar.beStaj.auth.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Kullanıcı için JWT üretir ve gelen token'ları doğrular.
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties properties;

    /**
     * Verilen kullanıcı için, rolünü claim olarak taşıyan imzalı bir JWT üretir.
     *
     * @param userDetails Token'ı üretilecek kimlik doğrulanmış kullanıcı
     * @return İmzalanmış, süresi belirlenmiş JWT
     */
    public String generateToken(UserDetails userDetails) {

        Date now = new Date();
        Date expiration = new Date(now.getTime() + properties.expirationMs());

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("role", userDetails.getAuthorities().iterator().next().getAuthority())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(getSigningKey())
                .compact();
    }

    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    /**
     * Token'ın imzasının/formatının geçerli olup olmadığını ve içindeki kullanıcı adının
     * verilen kullanıcıyla eşleşip eşleşmediğini kontrol eder.
     *
     * @param token       Doğrulanacak JWT
     * @param userDetails Token'ın ait olması beklenen kullanıcı
     * @return Token geçerli ve kullanıcıya aitse true, aksi halde false
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {

        try {
            return extractUsername(token).equals(userDetails.getUsername());
        } catch (JwtException exception) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }
}
