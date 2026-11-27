package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.Role;
import com.example.education_platform.Service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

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

    @Override
    public void sendAccountActivatedEmail(String to, String name) {
        send(to, "Your Education Platform account is active",
                "Hello " + name + ",\n\n"
                + "An administrator activated your account. You now have access to all your chapters and videos.\n\n"
                + "Log in here: " + frontendUrl + "/login\n");
    }

    @Override
    public void sendPendingReminderEmail(String to, String name, LocalDate deletionDate) {
        send(to, "Your Education Platform account is still waiting for activation",
                "Hello " + name + ",\n\n"
                + "Your account was created about a month ago and has not been activated yet. "
                + "Until it is, you can only watch the Other videos (how to use the platform, payment methods, news).\n\n"
                + "To get access to the courses, please contact an administrator. "
                + "Accounts that are never activated are deleted automatically: yours will be deleted on "
                + deletionDate + ".\n\n"
                + "Log in here: " + frontendUrl + "/login\n");
    }

    @Override
    public void sendPendingFinalWarningEmail(String to, String name, LocalDate deletionDate) {
        send(to, "Your Education Platform account will be deleted in one week",
                "Hello " + name + ",\n\n"
                + "Your account has still not been activated. It will be deleted on " + deletionDate
                + " if it is not activated before then.\n\n"
                + "To keep it, please contact an administrator now.\n\n"
                + "Log in here: " + frontendUrl + "/login\n");
    }

    @Override
    public void sendPairingNotificationEmail(String to, String name, String otherName, String otherRole) {
        send(to, "Your Education Platform account was linked",
                "Hello " + name + ",\n\n"
                + "Your account is now linked with the " + otherRole + " account of " + otherName + ".\n\n"
                + "If you did not do this, open My account on the platform and unlink it, "
                + "or contact an administrator.\n\n"
                + "Log in here: " + frontendUrl + "/login\n");
    }

    @Override
    public void sendSubscriptionStartedEmail(String to, String name, String subjectName, LocalDate lastDay) {
        send(to, "Your " + subjectName + " subscription has started",
                "Hello " + name + ",\n\n"
                + "Your " + subjectName + " subscription is active. You can watch all the " + subjectName
                + " chapters until " + lastDay + " (included).\n\n"
                + "Log in here: " + frontendUrl + "/login\n"
                + subscriptionFooter());
    }

    @Override
    public void sendSubscriptionRenewedEmail(String to, String name, String subjectName, LocalDate lastDay) {
        send(to, "Your " + subjectName + " subscription was renewed",
                "Hello " + name + ",\n\n"
                + "Your " + subjectName + " subscription was renewed. You can watch all the " + subjectName
                + " chapters until " + lastDay + " (included).\n\n"
                + "Log in here: " + frontendUrl + "/login\n"
                + subscriptionFooter());
    }

    @Override
    public void sendSubscriptionExpiringEmail(String to, String name, String subjectName, LocalDate lastDay, int daysLeft) {
        send(to, "Your " + subjectName + " subscription ends in " + daysLeft + " day(s)",
                "Hello " + name + ",\n\n"
                + "Your " + subjectName + " subscription ends in " + daysLeft + " day(s): the last day is " + lastDay + ".\n"
                + "You can renew it before it is over: after you pay, an administrator unlocks the next month "
                + "in advance, and you lose nothing.\n\n"
                + "Prices and offers: " + frontendUrl + "/prices\n"
                + subscriptionFooter());
    }

    @Override
    public void sendSubscriptionExpiredEmail(String to, String name, String subjectName, LocalDate lastDay) {
        send(to, "Your " + subjectName + " subscription has ended",
                "Hello " + name + ",\n\n"
                + "Your " + subjectName + " subscription ended on " + lastDay + ". "
                + "To watch the " + subjectName + " chapters again, pay and ask an administrator to renew it.\n\n"
                + "Prices and offers: " + frontendUrl + "/prices\n"
                + subscriptionFooter());
    }

    private String subscriptionFooter() {
        return "\nYou can turn these emails off in Settings: " + frontendUrl + "/settings\n";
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
