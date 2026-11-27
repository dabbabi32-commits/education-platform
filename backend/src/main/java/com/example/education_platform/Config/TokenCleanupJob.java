package com.example.education_platform.Config;

import com.example.education_platform.Repo.PairingCodeRepo;
import com.example.education_platform.Repo.PasswordResetTokenRepo;
import com.example.education_platform.Repo.RegistrationTokenRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

// Expired sign-up, invitation, password reset links and pairing codes are useless but would pile up in the database.
// Runs one minute after startup, then one hour after each run finishes.
@Slf4j
@Component
@RequiredArgsConstructor
public class TokenCleanupJob {

    private final RegistrationTokenRepo registrationTokenRepo;
    private final PasswordResetTokenRepo passwordResetTokenRepo;
    private final PairingCodeRepo pairingCodeRepo;

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1H")
    @Transactional
    public void deleteExpiredTokens() {
        Instant now = Instant.now();
        long registrations = registrationTokenRepo.deleteByExpiresAtBefore(now);
        long resets = passwordResetTokenRepo.deleteByExpiresAtBefore(now);
        long codes = pairingCodeRepo.deleteByExpiresAtBefore(now);
        if (registrations + resets + codes > 0) {
            log.info("Deleted {} expired registration link(s), {} password reset link(s) and {} pairing code(s)",
                    registrations, resets, codes);
        }
    }
}
