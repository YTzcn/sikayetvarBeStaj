package com.sikayetvar.beStaj.favorite.controller;

import com.sikayetvar.beStaj.book.dto.AuthorResponse;
import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.favorite.dto.FavoriteResponse;
import com.sikayetvar.beStaj.favorite.service.FavoriteService;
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
class FavoriteControllerTest {

    @Mock
    private FavoriteService favoriteService;

    private FavoriteController controller;

    @BeforeEach
    void setUp() {
        controller = new FavoriteController(favoriteService);
    }

    @Test
    void addFavorite_delegatesToServiceAndReturnsCreated() {
        Authentication authentication = userAuthentication("ahmet");
        FavoriteResponse expected = new FavoriteResponse(1L, 1L, Instant.now());
        when(favoriteService.addFavorite(1L, "ahmet")).thenReturn(expected);

        ResponseEntity<FavoriteResponse> actual = controller.addFavorite(1L, authentication);

        assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(actual.getBody()).isEqualTo(expected);
        assertThat(actual.getHeaders().getFirst("FavoriteId")).isEqualTo("1");
    }

    @Test
    void removeFavorite_delegatesToServiceWithAuthenticatedUsername() {
        Authentication authentication = userAuthentication("ahmet");

        controller.removeFavorite(1L, authentication);

        verify(favoriteService).removeFavorite(1L, "ahmet");
    }

    @Test
    void getFavorites_returnsOkWithFavoriteBooks() {
        Authentication authentication = userAuthentication("ahmet");
        BookResponse book = new BookResponse(1L, "1984", "978-0451524935", 1949,
                List.of(new AuthorResponse(1L, "George Orwell")));
        when(favoriteService.getFavoritesForUser("ahmet")).thenReturn(List.of(book));

        ResponseEntity<List<BookResponse>> actual = controller.getFavorites(authentication);

        assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(actual.getBody()).containsExactly(book);
    }

    @Test
    void getFavorites_returnsNoContentWhenEmpty() {
        Authentication authentication = userAuthentication("ahmet");
        when(favoriteService.getFavoritesForUser("ahmet")).thenReturn(List.of());

        ResponseEntity<List<BookResponse>> actual = controller.getFavorites(authentication);

        assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(actual.getBody()).isNull();
    }

    private static Authentication userAuthentication(String username) {
        return new UsernamePasswordAuthenticationToken(
                username, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }
}
