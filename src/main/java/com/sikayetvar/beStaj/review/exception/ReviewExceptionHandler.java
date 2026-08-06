package com.sikayetvar.beStaj.review.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Review modülünde oluşan hataları anlamlı HTTP yanıtlarına çevirir.
 */
@RestControllerAdvice(basePackages = "com.sikayetvar.beStaj.review")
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
}
