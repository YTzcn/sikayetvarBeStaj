package com.sikayetvar.beStaj.auth;

import com.sikayetvar.beStaj.auth.dto.LoginRequest;
import com.sikayetvar.beStaj.auth.dto.LoginResponse;
import com.sikayetvar.beStaj.book.dto.B1BookCreateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JwtAuthenticationFilter + SecurityConfig'in gerçek uçtan uca davranışını doğrular:
 * token yoksa 401, yanlış rolle 403, doğru rolle 200/204.
 * UserSeeder ile her test çalıştırmasında oluşan admin/user hesaplarını kullanır.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class SecurityIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void unauthenticatedRequest_returnsUnauthorized() {

        ResponseEntity<String> response = restTemplate.getForEntity("/api/books", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void userRole_cannotCreateBook() {

        String token = login("user", "user123");
        HttpHeaders headers = bearerHeaders(token);
        B1BookCreateRequest request = new B1BookCreateRequest("Test Kitap", null, 2020, List.of("Test Yazar"));

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/books", HttpMethod.POST, new HttpEntity<>(request, headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminRole_canListBooksWithValidToken() {

        String token = login("admin", "admin123");
        HttpHeaders headers = bearerHeaders(token);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/books", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.OK, HttpStatus.NO_CONTENT);
    }

    @Test
    void adminRole_canCreateBook() {

        String token = login("admin", "admin123");
        HttpHeaders headers = bearerHeaders(token);
        B1BookCreateRequest request = new B1BookCreateRequest("Admin Kitabı", null, 2021, List.of("Yazar"));

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/books", HttpMethod.POST, new HttpEntity<>(request, headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    private String login(String username, String password) {

        ResponseEntity<LoginResponse> response = restTemplate.postForEntity(
                "/auth/login", new LoginRequest(username, password), LoginResponse.class);

        return response.getBody().token();
    }

    private HttpHeaders bearerHeaders(String token) {

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        return headers;
    }
}
