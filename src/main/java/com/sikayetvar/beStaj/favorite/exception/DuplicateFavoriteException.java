package com.sikayetvar.beStaj.favorite.exception;

public class DuplicateFavoriteException extends RuntimeException {

    public DuplicateFavoriteException(Long bookId) {
        super("Bu kitap zaten favorilerinizde: " + bookId);
    }
}
