package com.sikayetvar.beStaj.review.controller;

import com.sikayetvar.beStaj.review.dto.BookReviewsResponse;
import com.sikayetvar.beStaj.review.dto.ReviewCreateRequest;
import com.sikayetvar.beStaj.review.dto.ReviewResponse;
import com.sikayetvar.beStaj.review.dto.ReviewUpdateRequest;
import com.sikayetvar.beStaj.review.dto.SentimentResponse;
import com.sikayetvar.beStaj.review.entity.Sentiment;
import com.sikayetvar.beStaj.review.service.ReviewService;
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

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewControllerTest {

    @Mock
    private ReviewService reviewService;

    private ReviewController controller;

    @BeforeEach
    void setUp() {
        controller = new ReviewController(reviewService);
    }

    @Test
    void createReview_delegatesToServiceAndReturnsCreated() {
        Authentication authentication = userAuthentication("ahmet");
        ReviewCreateRequest request = new ReviewCreateRequest(5, "Harika");
        ReviewResponse expected = new ReviewResponse(1L, 1L, "ahmet", 5, "Harika", Instant.now());
        when(reviewService.createReview(1L, request, "ahmet")).thenReturn(expected);

        ResponseEntity<ReviewResponse> actual = controller.createReview(1L, request, authentication);

        assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(actual.getBody()).isEqualTo(expected);
        assertThat(actual.getHeaders().getFirst("ReviewId")).isEqualTo("1");
    }

    @Test
    void getReviews_delegatesToServiceAndReturnsResponse() {
        BookReviewsResponse expected = new BookReviewsResponse(
                List.of(new ReviewResponse(1L, 1L, "ahmet", 5, "Harika", Instant.now())), 5.0, 1L);
        when(reviewService.getReviewsForBook(1L)).thenReturn(expected);

        BookReviewsResponse actual = controller.getReviews(1L);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void updateReview_delegatesToServiceWithAuthenticatedUsername() {
        Authentication authentication = userAuthentication("ahmet");
        ReviewUpdateRequest request = new ReviewUpdateRequest(4, "Güncellendi");
        ReviewResponse expected = new ReviewResponse(1L, 1L, "ahmet", 4, "Güncellendi", Instant.now());
        when(reviewService.updateReview(1L, request, "ahmet")).thenReturn(expected);

        ReviewResponse actual = controller.updateReview(1L, request, authentication);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void deleteReview_passesIsAdminFalseForRegularUser() {
        Authentication authentication = userAuthentication("ahmet");

        controller.deleteReview(1L, authentication);

        verify(reviewService).deleteReview(1L, "ahmet", false);
    }

    @Test
    void deleteReview_passesIsAdminTrueForAdmin() {
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "yonetici", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        controller.deleteReview(1L, authentication);

        verify(reviewService).deleteReview(1L, "yonetici", true);
    }

    @Test
    void analyzeSentiment_delegatesToServiceAndReturnsOk() {
        SentimentResponse expected = new SentimentResponse(Sentiment.POSITIVE, "Olumlu bir özet");
        when(reviewService.analyzeSentiment(1L)).thenReturn(expected);

        ResponseEntity<?> actual = controller.analyzeSentiment(1L);

        assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(actual.getBody()).isEqualTo(expected);
    }

    @Test
    void getSentiment_delegatesToServiceAndReturnsResponse() {
        SentimentResponse expected = new SentimentResponse(Sentiment.NEGATIVE, "Olumsuz bir özet");
        when(reviewService.getSentiment(1L)).thenReturn(expected);

        SentimentResponse actual = controller.getSentiment(1L);

        assertThat(actual).isEqualTo(expected);
    }

    private static Authentication userAuthentication(String username) {
        return new UsernamePasswordAuthenticationToken(
                username, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }
}
