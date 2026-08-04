package com.sikayetvar.beStaj.favorite.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class FavoriteExceptionHandlerTest {

    private final FavoriteExceptionHandler handler = new FavoriteExceptionHandler();

    @Test
    void handleDataIntegrityViolationException_returnsConflict() {
        ProblemDetail problemDetail = handler.handleDataIntegrityViolationException(
                new DataIntegrityViolationException("duplicate favorite"));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problemDetail.getDetail()).isEqualTo("Bu kitap zaten favorilerinizde.");
    }

    @Test
    void handleDuplicateFavoriteException_returnsConflict() {
        ProblemDetail problemDetail = handler.handleDuplicateFavoriteException(new DuplicateFavoriteException(1L));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problemDetail.getDetail()).isEqualTo("Bu kitap zaten favorilerinizde: 1");
    }
}
