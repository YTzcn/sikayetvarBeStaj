package com.sikayetvar.beStaj.favorite.service;

import com.sikayetvar.beStaj.auth.entity.Role;
import com.sikayetvar.beStaj.auth.entity.User;
import com.sikayetvar.beStaj.auth.repository.UserRepository;
import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.book.entity.Book;
import com.sikayetvar.beStaj.book.repository.BookRepository;
import com.sikayetvar.beStaj.common.exception.ResourceNotFoundException;
import com.sikayetvar.beStaj.favorite.dto.FavoriteResponse;
import com.sikayetvar.beStaj.favorite.entity.Favorite;
import com.sikayetvar.beStaj.favorite.exception.DuplicateFavoriteException;
import com.sikayetvar.beStaj.favorite.repository.FavoriteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceImplTest {

    @Mock
    private FavoriteRepository favoriteRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private UserRepository userRepository;

    private FavoriteServiceImpl favoriteService;

    @BeforeEach
    void setUp() {
        favoriteService = new FavoriteServiceImpl(favoriteRepository, bookRepository, userRepository);
    }

    @Test
    void addFavorite_savesNewFavoriteWhenNoneExists() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findAnyByBookIdAndUserIdNative(1L, null)).thenReturn(Optional.empty());
        when(favoriteRepository.save(any(Favorite.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FavoriteResponse response = favoriteService.addFavorite(1L, "ahmet");

        assertThat(response.bookId()).isEqualTo(book.getId());
    }

    @Test
    void addFavorite_throwsWhenAlreadyActivelyFavorited() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Favorite existing = new Favorite(book, user);

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findAnyByBookIdAndUserIdNative(1L, null)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> favoriteService.addFavorite(1L, "ahmet"))
                .isInstanceOf(DuplicateFavoriteException.class);
    }

    @Test
    void addFavorite_reactivatesSoftDeletedFavorite() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Favorite existing = new Favorite(book, user);
        existing.delete();

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findAnyByBookIdAndUserIdNative(1L, null)).thenReturn(Optional.of(existing));

        FavoriteResponse response = favoriteService.addFavorite(1L, "ahmet");

        assertThat(existing.isDeleted()).isFalse();
        assertThat(response.bookId()).isEqualTo(book.getId());
    }

    @Test
    void addFavorite_throwsWhenBookNotFound() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> favoriteService.addFavorite(99L, "ahmet"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void removeFavorite_marksFavoriteAsDeletedWithoutPhysicalDeletion() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Favorite favorite = new Favorite(book, user);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findByBookIdAndUserId(1L, null)).thenReturn(Optional.of(favorite));

        favoriteService.removeFavorite(1L, "ahmet");

        assertThat(favorite.isDeleted()).isTrue();
    }

    @Test
    void removeFavorite_throwsWhenNotFavorited() {
        User user = new User("ahmet", "hash", Role.USER);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findByBookIdAndUserId(1L, null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> favoriteService.removeFavorite(1L, "ahmet"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getFavoritesForUser_mapsFavoriteBooksInOrder() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Favorite favorite = new Favorite(book, user);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findByUserIdOrderByCreatedAtDesc(null)).thenReturn(List.of(favorite));

        List<BookResponse> responses = favoriteService.getFavoritesForUser("ahmet");

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().title()).isEqualTo("Simyacı");
    }

    @Test
    void getFavoritesForUser_returnsEmptyListWhenNoFavorites() {
        User user = new User("ahmet", "hash", Role.USER);

        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(favoriteRepository.findByUserIdOrderByCreatedAtDesc(null)).thenReturn(List.of());

        List<BookResponse> responses = favoriteService.getFavoritesForUser("ahmet");

        assertThat(responses).isEmpty();
    }
}
