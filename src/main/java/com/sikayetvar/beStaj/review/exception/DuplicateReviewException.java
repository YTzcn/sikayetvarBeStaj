package com.sikayetvar.beStaj.review.exception;

public class DuplicateReviewException extends RuntimeException {

    public DuplicateReviewException(Long bookId) {
        super("Bu kitaba zaten bir değerlendirme bıraktınız: " + bookId);
    }
}
