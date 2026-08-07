package com.sikayetvar.beStaj.review.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewExceptionHandlerTest {

    private final ReviewExceptionHandler handler = new ReviewExceptionHandler();

    @Test
    void handleDataIntegrityViolationException_returnsConflict() {
        ProblemDetail problemDetail = handler.handleDataIntegrityViolationException(
                new DataIntegrityViolationException("duplicate review"));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problemDetail.getDetail()).isEqualTo("Bu kitaba zaten bir değerlendirme bıraktınız.");
    }

    @Test
    void handleDuplicateReviewException_returnsConflict() {
        ProblemDetail problemDetail = handler.handleDuplicateReviewException(new DuplicateReviewException(1L));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problemDetail.getDetail()).isEqualTo("Bu kitaba zaten bir değerlendirme bıraktınız: 1");
    }

    @Test
    void handleSentimentParsingException_returnsInternalServerError() {
        ProblemDetail problemDetail = handler.handleSentimentParsingException(
                new SentimentParsingException("OpenAI modelinden geçerli bir JSON yanıtı alınamadı."));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(problemDetail.getDetail()).isEqualTo("OpenAI modelinden geçerli bir JSON yanıtı alınamadı.");
    }

    @Test
    void handleEmptyReviewCommentException_returnsBadRequest() {
        ProblemDetail problemDetail = handler.handleEmptyReviewCommentException(
                new EmptyReviewCommentException("Yorum metni olmayan bir değerlendirme için duygu analizi yapılamaz."));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problemDetail.getDetail())
                .isEqualTo("Yorum metni olmayan bir değerlendirme için duygu analizi yapılamaz.");
    }
}
