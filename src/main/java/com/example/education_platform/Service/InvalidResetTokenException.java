package com.example.education_platform.Service;

// Deliberately does not say whether the link was wrong or expired
public class InvalidResetTokenException extends RuntimeException {
    public InvalidResetTokenException() {
        super("This password reset link is invalid or has expired");
    }
}
