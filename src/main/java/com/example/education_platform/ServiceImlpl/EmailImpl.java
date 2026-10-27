package com.example.education_platform.ServiceImlpl;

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

    private void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
