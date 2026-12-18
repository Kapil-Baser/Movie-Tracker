package com.example.movieapi.exception;

public class GoogleTokenRevocationFailedException extends RuntimeException {
    public GoogleTokenRevocationFailedException(String message) {
        super(message);
    }

    public GoogleTokenRevocationFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
