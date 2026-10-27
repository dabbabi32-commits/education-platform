package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.RegistrationToken;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.RegistrationTokenRepo;
import com.example.education_platform.Repo.UserRepo;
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

    // Step 1: name + email. Always looks the same from the outside, so the endpoint
    // cannot be used to find out which emails already have an account.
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

        // Only the newest link per email stays valid
        tokenRepo.deleteByEmail(normalizedEmail);

        String rawToken = generateToken();
        RegistrationToken token = new RegistrationToken();
        token.setTokenHash(hash(rawToken));
        token.setName(cleanName);
        token.setEmail(normalizedEmail);
        token.setRole(role);
        token.setExpiresAt(Instant.now().plus(tokenHours, ChronoUnit.HOURS));
        tokenRepo.save(token);

        // If sending fails, an exception rolls this transaction back (no orphan token)
        emailService.sendRegistrationEmail(normalizedEmail, cleanName,
                frontendUrl + "/complete-registration?token=" + rawToken);
    }

    // Lets the page check the link before showing the form
    @Transactional(readOnly = true)
    public RegistrationToken verify(String rawToken) {
        return findValid(rawToken);
    }

    // Step 2: account name + password. Creates the real user and burns the token.
    @Transactional
    public User complete(String rawToken, String accountName, String password) {
        RegistrationToken token = findValid(rawToken);

        User user = new User();
        user.setName(token.getName());
        user.setEmail(token.getEmail());
        user.setRole(token.getRole());
        user.setAccountName(accountName.trim());
        user.setPassword(password); // hashed by UserService.createUser

        // Throws if the account name is taken: the link stays valid so the person can pick another one
        User saved = userService.createUser(user);
        tokenRepo.delete(token);
        return saved;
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
