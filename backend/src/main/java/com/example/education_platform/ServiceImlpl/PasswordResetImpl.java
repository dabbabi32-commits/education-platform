package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.PasswordResetToken;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.PasswordResetTokenRepo;
import com.example.education_platform.Repo.UserRepo;
import com.example.education_platform.Service.EmailService;
import com.example.education_platform.Service.InvalidResetTokenException;
import com.example.education_platform.Service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetImpl {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String[] FAKE_DOMAINS = {"gmail.com", "outlook.com", "yahoo.com", "hotmail.com"};
    private static final String HINT_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";

    private final PasswordResetTokenRepo tokenRepo;
    private final UserRepo userRepo;
    private final UserService userService;
    private final EmailService emailService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.reset.token-minutes:60}")
    private long tokenMinutes;

    // Only used as the key that makes the "fake" hints of unknown accounts stable and unpredictable
    @Value("${jwt.secret}")
    private String hintSecret;

    // Step 1: shows a hint of the email on the account, e.g. *****abc@gmail.com.
    // Unknown account names get a stable fake hint of the same shape, so the answer does not
    // directly reveal whether an account exists.
    public String emailHint(String accountName) {
        String name = accountName.trim();
        return userRepo.findByAccountName(name)
                .map(User::getEmail)
                .filter(email -> email != null && email.indexOf('@') > 0)
                .map(PasswordResetImpl::mask)
                .orElseGet(() -> fakeHint(name));
    }

    // Last 3 characters of the part before the @ (fewer for very short ones) and the full domain
    static String mask(String email) {
        int at = email.lastIndexOf('@');
        String local = email.substring(0, at);
        String domain = email.substring(at); // includes the @
        int visible = Math.min(3, local.length() / 2);
        return "*****" + local.substring(local.length() - visible) + domain;
    }

    // Step 2: the person types the full email. The answer is always the same, match or not.
    @Transactional
    public void requestReset(String accountName, String email) {
        String normalizedEmail = email.trim().toLowerCase();

        userRepo.findByAccountName(accountName.trim())
                .filter(u -> u.getEmail() != null && u.getEmail().equalsIgnoreCase(normalizedEmail))
                .ifPresent(user -> {
                    tokenRepo.deleteByUserId(user.getId()); // only the newest link stays valid

                    String rawToken = generateToken();
                    PasswordResetToken token = new PasswordResetToken();
                    token.setTokenHash(hash(rawToken));
                    token.setUserId(user.getId());
                    token.setExpiresAt(Instant.now().plus(tokenMinutes, ChronoUnit.MINUTES));
                    tokenRepo.save(token);

                    try {
                        emailService.sendPasswordResetEmail(user.getEmail(), user.getName(),
                                frontendUrl + "/reset-password?token=" + rawToken, tokenMinutes);
                    } catch (MailException e) {
                        // Not reported to the caller: an error only on matching accounts would reveal a match
                        log.error("Could not send the password reset email", e);
                    }
                });
    }

    // Lets the page check the link before showing the form
    @Transactional(readOnly = true)
    public User verify(String rawToken) {
        PasswordResetToken token = findValid(rawToken);
        return userRepo.findById(token.getUserId()).orElseThrow(InvalidResetTokenException::new);
    }

    // Step 3: sets the new password. Fails (and keeps the link valid) if it equals the old one.
    @Transactional
    public void reset(String rawToken, String newPassword) {
        PasswordResetToken token = findValid(rawToken);
        User user = userRepo.findById(token.getUserId()).orElseThrow(InvalidResetTokenException::new);

        userService.changePassword(user.getId(), newPassword);
        tokenRepo.deleteByUserId(user.getId());
    }

    private PasswordResetToken findValid(String rawToken) {
        return tokenRepo.findByTokenHash(hash(rawToken))
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(InvalidResetTokenException::new);
    }

    private String fakeHint(String accountName) {
        byte[] h = hmac(accountName);
        StringBuilder hint = new StringBuilder("*****");
        for (int i = 0; i < 3; i++) {
            hint.append(HINT_CHARS.charAt((h[i] & 0xFF) % HINT_CHARS.length()));
        }
        hint.append('@').append(FAKE_DOMAINS[(h[3] & 0xFF) % FAKE_DOMAINS.length]);
        return hint.toString();
    }

    private byte[] hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hintSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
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
