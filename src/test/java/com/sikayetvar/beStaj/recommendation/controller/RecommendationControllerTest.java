package com.sikayetvar.beStaj.recommendation.controller;

import com.sikayetvar.beStaj.book.dto.AuthorResponse;
import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.recommendation.dto.RecommendedBookResponse;
import com.sikayetvar.beStaj.recommendation.service.RecommendationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationControllerTest {

    @Mock
    private RecommendationService recommendationService;

    private RecommendationController controller;

    @BeforeEach
    void setUp() {
        controller = new RecommendationController(recommendationService);
    }

    @Test
    void getRecommendations_returnsOkWithRecommendations() {
        Authentication authentication = userAuthentication("ahmet");
        BookResponse book = new BookResponse(1L, "1984", "978-0451524935", 1949,
                List.of(new AuthorResponse(1L, "George Orwell")));
        RecommendedBookResponse recommendation = new RecommendedBookResponse(book, 5.0);
        when(recommendationService.getRecommendationsForUser("ahmet")).thenReturn(List.of(recommendation));

        ResponseEntity<List<RecommendedBookResponse>> actual = controller.getRecommendations(authentication);

        assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(actual.getBody()).containsExactly(recommendation);
    }

    @Test
    void getRecommendations_returnsNoContentWhenEmpty() {
        Authentication authentication = userAuthentication("ahmet");
        when(recommendationService.getRecommendationsForUser("ahmet")).thenReturn(List.of());

        ResponseEntity<List<RecommendedBookResponse>> actual = controller.getRecommendations(authentication);

        assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(actual.getBody()).isNull();
    }

    private static Authentication userAuthentication(String username) {
        return new UsernamePasswordAuthenticationToken(
                username, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }
}
