package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.Role;
import com.example.education_platform.Service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

// Plain-text emails. User input (the name) only goes in the body, never in the subject or headers.
@Service
@RequiredArgsConstructor
public class EmailImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:no-reply@educationplatform.local}")
    private String from;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.registration.token-hours:24}")
    private long tokenHours;

    @Value("${app.invitation.token-hours:72}")
    private long invitationHours;

    @Override
    public void sendRegistrationEmail(String to, String name, String link) {
        send(to, "Complete your Education Platform registration",
                "Hello " + name + ",\n\n"
                + "Thank you for signing up. To finish creating your account, open this link and "
                + "choose your account name and password:\n\n"
                + link + "\n\n"
                + "The link is valid for " + tokenHours + " hours and can be used only once.\n"
                + "If you did not request this, you can safely ignore this email.\n");
    }

    @Override
    public void sendAlreadyRegisteredEmail(String to, String name) {
        send(to, "You already have an Education Platform account",
                "Hello " + name + ",\n\n"
                + "Someone (hopefully you) tried to sign up with this email address, "
                + "but an account already exists for it.\n\n"
                + "You can log in here: " + frontendUrl + "/login\n\n"
                + "If this wasn't you, you can safely ignore this email.\n");
    }

    @Override
    public void sendInvitationEmail(String to, String name, Role role, String link) {
        String roleText = role == Role.ADMIN ? "an administrator" : "a teacher";
        send(to, "You have been invited to Education Platform",
                "Hello " + name + ",\n\n"
                + "You have been invited to join Education Platform as " + roleText + ".\n"
                + "To create your account, open this link and choose your account name and password:\n\n"
                + link + "\n\n"
                + "The link is valid for " + invitationHours + " hours and can be used only once.\n"
                + "If you were not expecting this invitation, you can safely ignore this email.\n");
    }

    @Override
    public void sendPasswordResetEmail(String to, String name, String link, long validMinutes) {
        send(to, "Reset your Education Platform password",
                "Hello " + name + ",\n\n"
                + "We received a request to reset the password of your account. "
                + "Open this link to choose a new password:\n\n"
                + link + "\n\n"
                + "The link is valid for " + validMinutes + " minutes and can be used only once.\n"
                + "If you did not ask for this, ignore this email: your password stays the same.\n");
    }

    private void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
