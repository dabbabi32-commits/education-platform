package com.example.education_platform.Service;

public interface EmailService {
    void sendRegistrationEmail(String to, String name, String link);
    void sendAlreadyRegisteredEmail(String to, String name);
}
