package com.sikayetvar.beStaj.book.exception;

public class TagParsingException extends RuntimeException {

    public TagParsingException(String message) {
        super(message);
    }

    public TagParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
