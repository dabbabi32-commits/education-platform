package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.AccountStatus;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.RegistrationToken;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.RegistrationTokenRepo;
import com.example.education_platform.Repo.UserRepo;
import com.example.education_platform.Service.DuplicateAccountException;
import com.example.education_platform.Service.EmailService;
import com.example.education_platform.Service.InvalidRegistrationTokenException;
import com.example.education_platform.Service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class RegistrationImpl {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RegistrationTokenRepo tokenRepo;
    private final UserRepo userRepo;
    private final UserService userService;
    private final EmailService emailService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.registration.token-hours:24}")
    private long tokenHours;

    @Value("${app.invitation.token-hours:72}")
    private long invitationHours;

    // Public sign-up, step 1: name + email. Always looks the same from the outside, so the
    // endpoint cannot be used to find out which emails already have an account.
    @Transactional
    public void start(String name, String email, Role role) {
        if (role != Role.STUDENT && role != Role.PARENT) {
            throw new IllegalArgumentException("Only STUDENT or PARENT accounts can be created this way");
        }
        String cleanName = name.trim();
        String normalizedEmail = email.trim().toLowerCase();

        if (userRepo.existsByEmail(normalizedEmail)) {
            emailService.sendAlreadyRegisteredEmail(normalizedEmail, cleanName);
            return;
        }

        String link = createToken(cleanName, normalizedEmail, role, tokenHours);
        // If sending fails, an exception rolls this transaction back (no orphan token)
        emailService.sendRegistrationEmail(normalizedEmail, cleanName, link);
    }

    // Admin invitation: only TEACHER or ADMIN. The invited person finishes the account with the
    // same page and the same step 2 as everybody else, so the admin never sees their password.
    @Transactional
    public void invite(String name, String email, Role role) {
        if (role != Role.TEACHER && role != Role.ADMIN) {
            throw new IllegalArgumentException("Invitations are only for TEACHER or ADMIN accounts");
        }
        String cleanName = name.trim();
        String normalizedEmail = email.trim().toLowerCase();

        // The caller is an authenticated admin, so telling them the address is taken is fine
        if (userRepo.existsByEmail(normalizedEmail)) {
            throw new DuplicateAccountException("An account with this email already exists");
        }

        String link = createToken(cleanName, normalizedEmail, role, invitationHours);
        emailService.sendInvitationEmail(normalizedEmail, cleanName, role, link);
    }

    // Lets the page check the link before showing the form
    @Transactional(readOnly = true)
    public RegistrationToken verify(String rawToken) {
        return findValid(rawToken);
    }

    // Step 2 (sign-up and invitations): account name + password. Creates the real user and burns the token.
    @Transactional
    public User complete(String rawToken, String accountName, String password, String phoneNumber, Grade grade) {
        RegistrationToken token = findValid(rawToken);

        User user = new User();
        user.setName(token.getName());
        user.setEmail(token.getEmail());
        user.setRole(token.getRole());
        user.setAccountName(accountName.trim());
        user.setPhoneNumber(normalizePhone(phoneNumber));

        // A student has to say which grade they are in (one specific grade, never ALL)
        if (token.getRole() == Role.STUDENT) {
            if (grade == null || grade == Grade.ALL) {
                throw new IllegalArgumentException("Please choose your grade");
            }
            user.getGrades().add(grade);

            // New students wait for an admin before they get the chapters
            user.setAccountStatus(AccountStatus.PENDING);
            user.setStatusChangedAt(Instant.now());
        }
        user.setPassword(password); // hashed by UserService.createUser

        // Throws if the account name is taken: the link stays valid so the person can pick another one
        User saved = userService.createUser(user);
        tokenRepo.delete(token);
        return saved;
    }

    // Stores a pending sign-up (only the newest link per email stays valid) and returns the link to email
    private String createToken(String name, String email, Role role, long hours) {
        tokenRepo.deleteByEmail(email);

        String rawToken = generateToken();
        RegistrationToken token = new RegistrationToken();
        token.setTokenHash(hash(rawToken));
        token.setName(name);
        token.setEmail(email);
        token.setRole(role);
        token.setExpiresAt(Instant.now().plus(hours, ChronoUnit.HOURS));
        tokenRepo.save(token);

        return frontendUrl + "/complete-registration?token=" + rawToken;
    }

    // Spaces are removed; an empty value means "no phone number"
    private static String normalizePhone(String phone) {
        if (phone == null) return null;
        String cleaned = phone.replace(" ", "");
        return cleaned.isEmpty() ? null : cleaned;
    }

    private RegistrationToken findValid(String rawToken) {
        return tokenRepo.findByTokenHash(hash(rawToken))
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(InvalidRegistrationTokenException::new);
    }

    private static String generateToken() {
        byte[] bytes = new byte[32]; // 256 bits of randomness
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
