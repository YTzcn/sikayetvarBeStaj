package com.sikayetvar.beStaj.review.service;

import com.sikayetvar.beStaj.auth.entity.Role;
import com.sikayetvar.beStaj.auth.entity.User;
import com.sikayetvar.beStaj.auth.repository.UserRepository;
import com.sikayetvar.beStaj.book.entity.Book;
import com.sikayetvar.beStaj.book.repository.BookRepository;
import com.sikayetvar.beStaj.common.exception.ResourceNotFoundException;
import com.sikayetvar.beStaj.review.dto.BookReviewsResponse;
import com.sikayetvar.beStaj.review.dto.ReviewCreateRequest;
import com.sikayetvar.beStaj.review.dto.ReviewResponse;
import com.sikayetvar.beStaj.review.dto.ReviewUpdateRequest;
import com.sikayetvar.beStaj.review.entity.Review;
import com.sikayetvar.beStaj.review.exception.DuplicateReviewException;
import com.sikayetvar.beStaj.review.repository.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private UserRepository userRepository;

    private ReviewServiceImpl reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewServiceImpl(reviewRepository, bookRepository, userRepository);
    }

    @Test
    void createReview_savesAndReturnsResponse() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        ReviewCreateRequest request = new ReviewCreateRequest(5, "Harika bir kitap");

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(reviewRepository.findByBookIdAndUserId(1L, null)).thenReturn(Optional.empty());
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReviewResponse response = reviewService.createReview(1L, request, "ahmet");

        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.comment()).isEqualTo("Harika bir kitap");
        assertThat(response.username()).isEqualTo("ahmet");
    }

    @Test
    void createReview_throwsWhenBookNotFound() {
        ReviewCreateRequest request = new ReviewCreateRequest(5, "Yorum");
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.createReview(99L, request, "ahmet"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void createReview_throwsWhenUserAlreadyReviewedBook() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review existing = new Review(book, user, 4, "Önceki yorum");
        ReviewCreateRequest request = new ReviewCreateRequest(5, "Yeni yorum");

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(reviewRepository.findByBookIdAndUserId(1L, null)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> reviewService.createReview(1L, request, "ahmet"))
                .isInstanceOf(DuplicateReviewException.class);

        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void getReviewsForBook_returnsReviewsWithAverageRating() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 4, "İyi");

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(reviewRepository.findByBookIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(review));
        when(reviewRepository.averageRatingForBook(1L)).thenReturn(4.0);
        when(reviewRepository.countByBookId(1L)).thenReturn(1L);

        BookReviewsResponse response = reviewService.getReviewsForBook(1L);

        assertThat(response.reviews()).hasSize(1);
        assertThat(response.averageRating()).isEqualTo(4.0);
        assertThat(response.reviewCount()).isEqualTo(1L);
    }

    @Test
    void getReviewsForBook_returnsZeroAverageWhenNoReviews() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(reviewRepository.findByBookIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());
        when(reviewRepository.averageRatingForBook(1L)).thenReturn(null);
        when(reviewRepository.countByBookId(1L)).thenReturn(0L);

        BookReviewsResponse response = reviewService.getReviewsForBook(1L);

        assertThat(response.reviews()).isEmpty();
        assertThat(response.averageRating()).isEqualTo(0.0);
    }

    @Test
    void getReviewsForBook_throwsWhenBookNotFound() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.getReviewsForBook(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateReview_updatesRatingAndCommentWhenOwner() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        ReviewUpdateRequest request = new ReviewUpdateRequest(5, "Aslında harikaymış");

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        ReviewResponse response = reviewService.updateReview(1L, request, "ahmet");

        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.comment()).isEqualTo("Aslında harikaymış");
    }

    @Test
    void updateReview_throwsWhenNotOwner() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        ReviewUpdateRequest request = new ReviewUpdateRequest(5, "Başkasının yorumu");

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.updateReview(1L, request, "mehmet"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateReview_throwsWhenNotFound() {
        ReviewUpdateRequest request = new ReviewUpdateRequest(5, "Yorum");
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.updateReview(99L, request, "ahmet"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteReview_marksOwnReviewAsDeletedWithoutPhysicalDeletion() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        reviewService.deleteReview(1L, "ahmet", false);

        assertThat(review.isDeleted()).isTrue();
        verify(reviewRepository, never()).delete(any(Review.class));
    }

    @Test
    void deleteReview_adminCanDeleteAnyReview() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        reviewService.deleteReview(1L, "baskaAdmin", true);

        assertThat(review.isDeleted()).isTrue();
    }

    @Test
    void deleteReview_throwsWhenNotOwnerAndNotAdmin() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.deleteReview(1L, "mehmet", false))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(review.isDeleted()).isFalse();
        verify(reviewRepository, never()).delete(any(Review.class));
    }

    @Test
    void deleteReview_throwsWhenNotFound() {
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.deleteReview(99L, "ahmet", false))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
