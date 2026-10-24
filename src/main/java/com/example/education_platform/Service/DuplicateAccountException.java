package com.example.education_platform.Service;

public class DuplicateAccountException extends RuntimeException {
    public DuplicateAccountException(String accountName) {
        super("An account named '" + accountName + "' already exists");
    }
}