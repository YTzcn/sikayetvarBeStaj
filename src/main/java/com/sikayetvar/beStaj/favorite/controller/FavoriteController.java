package com.sikayetvar.beStaj.favorite.controller;

import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.favorite.dto.FavoriteResponse;
import com.sikayetvar.beStaj.favorite.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    /**
     * Verilen kitabı giriş yapmış kullanıcının favorilerine ekler
     *
     * @param bookId         Favoriye eklenecek kitabın id değeri
     * @param authentication Giriş yapmış kullanıcı bilgisi
     * @return Oluşturulan favori kaydı
     */
    @PostMapping("/api/books/{bookId}/favorites")
    public ResponseEntity<FavoriteResponse> addFavorite(@PathVariable Long bookId, Authentication authentication) {

        FavoriteResponse created = favoriteService.addFavorite(bookId, authentication.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .header("FavoriteId", created.id().toString())
                .body(created);
    }

    /**
     * Verilen kitabı giriş yapmış kullanıcının favorilerinden çıkarır
     *
     * @param bookId         Favoriden çıkarılacak kitabın id değeri
     * @param authentication Giriş yapmış kullanıcı bilgisi
     */
    @DeleteMapping("/api/books/{bookId}/favorites")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(@PathVariable Long bookId, Authentication authentication) {

        favoriteService.removeFavorite(bookId, authentication.getName());
    }

    /**
     * Giriş yapmış kullanıcının favori kitaplarını listeler
     *
     * @param authentication Giriş yapmış kullanıcı bilgisi
     * @return Kayıt varsa 200 ve favori kitaplar, yoksa 204
     */
    @GetMapping("/api/favorites")
    public ResponseEntity<List<BookResponse>> getFavorites(Authentication authentication) {

        List<BookResponse> favorites = favoriteService.getFavoritesForUser(authentication.getName());

        return favorites.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(favorites);
    }
}
