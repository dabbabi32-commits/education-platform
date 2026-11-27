package com.example.education_platform.Service;

// Answered with HTTP 409: what the person saw is no longer what is in the database
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
