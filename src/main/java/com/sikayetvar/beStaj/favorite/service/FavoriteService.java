package com.sikayetvar.beStaj.favorite.service;

import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.favorite.dto.FavoriteResponse;

import java.util.List;

public interface FavoriteService {

    FavoriteResponse addFavorite(Long bookId, String username);

    void removeFavorite(Long bookId, String username);

    List<BookResponse> getFavoritesForUser(String username);
}
