package com.sikayetvar.beStaj.review.exception;

public class SentimentParsingException extends RuntimeException {

    public SentimentParsingException(String message) {
        super(message);
    }

    public SentimentParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
