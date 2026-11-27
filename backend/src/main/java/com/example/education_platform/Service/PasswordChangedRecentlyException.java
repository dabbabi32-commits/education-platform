package com.example.education_platform.Service;

// Thrown at login when the wrong password typed is the one that was replaced recently
public class PasswordChangedRecentlyException extends RuntimeException {
    public PasswordChangedRecentlyException() {
        super("Your password was changed recently. Please use your new password, or reset it if you forgot it.");
    }
}
