package com.example.education_platform.Service;

// Answered with HTTP 429
public class TooManyAttemptsException extends RuntimeException {
    public TooManyAttemptsException(String message) {
        super(message);
    }
}
