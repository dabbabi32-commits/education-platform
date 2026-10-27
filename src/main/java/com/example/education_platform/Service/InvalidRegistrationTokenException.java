package com.example.education_platform.Service;

// Deliberately does not say whether the link was wrong or expired
public class InvalidRegistrationTokenException extends RuntimeException {
    public InvalidRegistrationTokenException() {
        super("This registration link is invalid or has expired");
    }
}
