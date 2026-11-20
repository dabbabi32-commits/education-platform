package com.example.education_platform.Service;

import com.example.education_platform.Model.Role;

import java.time.LocalDate;

public interface EmailService {
    void sendRegistrationEmail(String to, String name, String link);
    void sendAlreadyRegisteredEmail(String to, String name);
    void sendInvitationEmail(String to, String name, Role role, String link);
    void sendPasswordResetEmail(String to, String name, String link, long validMinutes);

    // Account activation
    void sendAccountActivatedEmail(String to, String name);
    void sendPendingReminderEmail(String to, String name, LocalDate deletionDate);
    void sendPendingFinalWarningEmail(String to, String name, LocalDate deletionDate);

    // Sent to both accounts when a parent and a student get linked
    void sendPairingNotificationEmail(String to, String name, String otherName, String otherRole);
}
