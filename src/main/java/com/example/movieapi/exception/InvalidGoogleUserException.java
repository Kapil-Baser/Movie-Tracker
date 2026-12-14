package com.example.movieapi.exception;

public class InvalidGoogleUserException extends RuntimeException {
    public InvalidGoogleUserException(String message) {
        super(message);
    }
}
