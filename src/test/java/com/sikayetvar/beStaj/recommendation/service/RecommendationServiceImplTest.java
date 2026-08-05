package com.sikayetvar.beStaj.recommendation.service;

import com.sikayetvar.beStaj.auth.entity.Role;
import com.sikayetvar.beStaj.auth.entity.User;
import com.sikayetvar.beStaj.auth.repository.UserRepository;
import com.sikayetvar.beStaj.book.entity.Author;
import com.sikayetvar.beStaj.book.entity.Book;
import com.sikayetvar.beStaj.book.repository.BookRepository;
import com.sikayetvar.beStaj.common.exception.ResourceNotFoundException;
import com.sikayetvar.beStaj.favorite.repository.FavoriteRepository;
import com.sikayetvar.beStaj.recommendation.dto.RecommendedBookResponse;
import com.sikayetvar.beStaj.review.repository.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceImplTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private FavoriteRepository favoriteRepository;

    @Mock
    private UserRepository userRepository;

    private RecommendationServiceImpl recommendationService;

    @BeforeEach
    void setUp() {
        recommendationService =
                new RecommendationServiceImpl(bookRepository, reviewRepository, favoriteRepository, userRepository);
    }

    @Test
    void getRecommendationsForUser_returnsEmptyListWhenUserHasNoSignal() {
        User user = withId(new User("ahmet", "hash", Role.USER), 1L);
        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findBookIdsByUserId(1L)).thenReturn(List.of());
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());

        List<RecommendedBookResponse> result = recommendationService.getRecommendationsForUser("ahmet");

        assertThat(result).isEmpty();
    }

    @Test
    void getRecommendationsForUser_throwsWhenUserNotFound() {
        when(userRepository.findByUsername("yok")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recommendationService.getRecommendationsForUser("yok"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getRecommendationsForUser_recommendsBookFavoritedByOtherUsersWithSameTaste() {
        User user = withId(new User("ahmet", "hash", Role.USER), 1L);
        Book bookA = withId(new Book("Kitap A", "isbn-a", 2000), 1L);
        Book bookB = withId(new Book("Kitap B", "isbn-b", 2001), 2L);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findBookIdsByUserId(1L)).thenReturn(List.of(1L));
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());

        // Kitap A'yı favorileyen başka bir kullanıcı (id=2), o da hem A hem B'yi favorilemiş
        when(favoriteRepository.findUserIdsByBookId(1L)).thenReturn(List.of(2L));
        when(reviewRepository.findUserIdsByBookIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());
        when(favoriteRepository.findBookIdsByUserId(2L)).thenReturn(List.of(1L, 2L));
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(2L, 4)).thenReturn(List.of());

        when(bookRepository.findAllById(any())).thenReturn(List.of(bookA));
        when(bookRepository.findAll()).thenReturn(List.of(bookA, bookB));
        when(bookRepository.findById(2L)).thenReturn(Optional.of(bookB));

        List<RecommendedBookResponse> result = recommendationService.getRecommendationsForUser("ahmet");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().book().id()).isEqualTo(2L);
        assertThat(result.getFirst().score()).isEqualTo(3.0);
    }

    @Test
    void getRecommendationsForUser_countsOverlappingSignalUserOnlyOnce() {
        User user = withId(new User("ahmet", "hash", Role.USER), 1L);
        Book bookA = withId(new Book("Kitap A", "isbn-a", 2000), 1L);
        Book bookB = withId(new Book("Kitap B", "isbn-b", 2001), 2L);
        Book bookC = withId(new Book("Kitap C", "isbn-c", 2002), 3L);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        // Biz hem A hem B'yi beğeniyoruz
        when(favoriteRepository.findBookIdsByUserId(1L)).thenReturn(List.of(1L, 2L));
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());

        // Zeynep (id=2) hem A'yı hem B'yi de beğenmiş - iki kitabımızda da "signal user" olarak çıkıyor,
        // ama tek kişi olduğu için katkısı sadece bir kez sayılmalı (6.0 değil, 3.0)
        when(favoriteRepository.findUserIdsByBookId(1L)).thenReturn(List.of(2L));
        when(favoriteRepository.findUserIdsByBookId(2L)).thenReturn(List.of(2L));
        when(reviewRepository.findUserIdsByBookIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());
        when(reviewRepository.findUserIdsByBookIdAndRatingGreaterThanEqual(2L, 4)).thenReturn(List.of());

        when(favoriteRepository.findBookIdsByUserId(2L)).thenReturn(List.of(1L, 2L, 3L));
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(2L, 4)).thenReturn(List.of());

        when(bookRepository.findAllById(any())).thenReturn(List.of(bookA, bookB));
        when(bookRepository.findAll()).thenReturn(List.of(bookA, bookB, bookC));
        when(bookRepository.findById(3L)).thenReturn(Optional.of(bookC));

        List<RecommendedBookResponse> result = recommendationService.getRecommendationsForUser("ahmet");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().book().id()).isEqualTo(3L);
        assertThat(result.getFirst().score()).isEqualTo(3.0);
    }

    @Test
    void getRecommendationsForUser_recommendsBookWithSharedAuthor() {
        User user = withId(new User("ahmet", "hash", Role.USER), 1L);
        Author sharedAuthor = withId(new Author("Ortak Yazar"), 10L);
        Book bookA = withId(new Book("Kitap A", "isbn-a", 2000), 1L);
        bookA.addAuthor(sharedAuthor);
        Book bookC = withId(new Book("Kitap C", "isbn-c", 2005), 3L);
        bookC.addAuthor(sharedAuthor);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findBookIdsByUserId(1L)).thenReturn(List.of(1L));
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());

        when(favoriteRepository.findUserIdsByBookId(1L)).thenReturn(List.of());
        when(reviewRepository.findUserIdsByBookIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());

        when(bookRepository.findAllById(any())).thenReturn(List.of(bookA));
        when(bookRepository.findAll()).thenReturn(List.of(bookA, bookC));
        when(bookRepository.findById(3L)).thenReturn(Optional.of(bookC));

        List<RecommendedBookResponse> result = recommendationService.getRecommendationsForUser("ahmet");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().book().id()).isEqualTo(3L);
        assertThat(result.getFirst().score()).isEqualTo(2.0);
    }

    @Test
    void getRecommendationsForUser_combinesCollaborativeAndContentScores() {
        User user = withId(new User("ahmet", "hash", Role.USER), 1L);
        Author sharedAuthor = withId(new Author("Ortak Yazar"), 10L);
        Book bookA = withId(new Book("Kitap A", "isbn-a", 2000), 1L);
        bookA.addAuthor(sharedAuthor);
        Book bookB = withId(new Book("Kitap B", "isbn-b", 2001), 2L);
        bookB.addAuthor(sharedAuthor);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findBookIdsByUserId(1L)).thenReturn(List.of(1L));
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());

        when(favoriteRepository.findUserIdsByBookId(1L)).thenReturn(List.of(2L));
        when(reviewRepository.findUserIdsByBookIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of());
        when(favoriteRepository.findBookIdsByUserId(2L)).thenReturn(List.of(2L));
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(2L, 4)).thenReturn(List.of());

        when(bookRepository.findAllById(any())).thenReturn(List.of(bookA));
        when(bookRepository.findAll()).thenReturn(List.of(bookA, bookB));
        when(bookRepository.findById(2L)).thenReturn(Optional.of(bookB));

        List<RecommendedBookResponse> result = recommendationService.getRecommendationsForUser("ahmet");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().score()).isEqualTo(3.0 + 2.0);
    }

    @Test
    void getRecommendationsForUser_excludesBooksAlreadyLiked() {
        User user = withId(new User("ahmet", "hash", Role.USER), 1L);
        Author sharedAuthor = withId(new Author("Ortak Yazar"), 10L);
        Book bookA = withId(new Book("Kitap A", "isbn-a", 2000), 1L);
        bookA.addAuthor(sharedAuthor);
        Book bookB = withId(new Book("Kitap B", "isbn-b", 2001), 2L);
        bookB.addAuthor(sharedAuthor);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        // hem favorilenmiş (A) hem yüksek puanlanmış (B) - ikisi de "beğenilen" sayılıyor
        when(favoriteRepository.findBookIdsByUserId(1L)).thenReturn(List.of(1L));
        when(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(1L, 4)).thenReturn(List.of(2L));

        when(favoriteRepository.findUserIdsByBookId(anyLong())).thenReturn(List.of());
        when(reviewRepository.findUserIdsByBookIdAndRatingGreaterThanEqual(anyLong(), eq(4))).thenReturn(List.of());

        when(bookRepository.findAllById(any())).thenReturn(List.of(bookA, bookB));
        when(bookRepository.findAll()).thenReturn(List.of(bookA, bookB));

        List<RecommendedBookResponse> result = recommendationService.getRecommendationsForUser("ahmet");

        assertThat(result).isEmpty();
    }

    private static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
