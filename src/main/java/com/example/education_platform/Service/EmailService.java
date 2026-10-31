package com.example.education_platform.Service;

import com.example.education_platform.Model.Role;

public interface EmailService {
    void sendRegistrationEmail(String to, String name, String link);
    void sendAlreadyRegisteredEmail(String to, String name);
    void sendInvitationEmail(String to, String name, Role role, String link);
    void sendPasswordResetEmail(String to, String name, String link, long validMinutes);
}
