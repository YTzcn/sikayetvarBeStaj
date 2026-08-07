package com.sikayetvar.beStaj.review.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Review modülünde oluşan hataları anlamlı HTTP yanıtlarına çevirir.
 */
@RestControllerAdvice(basePackages = "com.sikayetvar.beStaj.review")
@Slf4j
public class ReviewExceptionHandler {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolationException(DataIntegrityViolationException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Bu kitaba zaten bir değerlendirme bıraktınız.");
        problemDetail.setTitle("Değerlendirme kaydedilemedi");
        return problemDetail;
    }

    @ExceptionHandler(DuplicateReviewException.class)
    public ProblemDetail handleDuplicateReviewException(DuplicateReviewException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problemDetail.setTitle("Değerlendirme kaydedilemedi");
        return problemDetail;
    }

    @ExceptionHandler(SentimentParsingException.class)
    public ProblemDetail handleSentimentParsingException(SentimentParsingException exception) {

        log.error(exception.getMessage(), exception);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, exception.getMessage());
        problemDetail.setTitle("Duygu analizi üretilemedi");

        return problemDetail;
    }

    @ExceptionHandler(EmptyReviewCommentException.class)
    public ProblemDetail handleEmptyReviewCommentException(EmptyReviewCommentException exception) {

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problemDetail.setTitle("Duygu analizi yapılamadı");

        return problemDetail;
    }
}
