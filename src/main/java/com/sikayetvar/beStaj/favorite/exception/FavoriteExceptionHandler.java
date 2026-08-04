package com.sikayetvar.beStaj.favorite.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Favorite modülünde oluşan hataları anlamlı HTTP yanıtlarına çevirir.
 */
@RestControllerAdvice(basePackages = "com.sikayetvar.beStaj.favorite")
public class FavoriteExceptionHandler {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolationException(DataIntegrityViolationException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Bu kitap zaten favorilerinizde.");
        problemDetail.setTitle("Favori kaydedilemedi");
        return problemDetail;
    }

    @ExceptionHandler(DuplicateFavoriteException.class)
    public ProblemDetail handleDuplicateFavoriteException(DuplicateFavoriteException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problemDetail.setTitle("Favori kaydedilemedi");
        return problemDetail;
    }
}
