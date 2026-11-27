package com.example.education_platform.Service;

// Deliberately does not say whether the code was wrong or expired
public class InvalidPairingCodeException extends RuntimeException {
    public InvalidPairingCodeException() {
        super("This code is invalid or has expired");
    }
}
