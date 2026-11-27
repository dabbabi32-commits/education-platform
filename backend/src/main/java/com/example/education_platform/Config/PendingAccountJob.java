package com.example.education_platform.Config;

import com.example.education_platform.Model.AccountStatus;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.UserRepo;
import com.example.education_platform.Service.EmailService;
import com.example.education_platform.Service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

// A student who signed up and is never activated is deleted after 2 months, with two emails:
// one after 1 month and a final one 1 week before the deletion.
//
// Normal settings (application.properties):
//   app.pending.unit=DAYS   app.pending.delete-after=60   app.pending.first-warning-after=30
//   app.pending.final-warning-before=7   app.pending.check-interval=PT6H   app.pending.initial-delay=PT2M
//
// To test in a few minutes, use the unit MINUTES (see the answer that came with this file).
// The job only runs at the rhythm of "check-interval": nothing happens between two runs.
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingAccountJob {

    private final UserRepo userRepo;
    private final UserService userService;
    private final EmailService emailService;

    @Value("${app.pending.unit:DAYS}")
    private String unitName;

    @Value("${app.pending.delete-after:60}")
    private long deleteAfter;

    @Value("${app.pending.first-warning-after:30}")
    private long firstWarningAfter;

    @Value("${app.pending.final-warning-before:7}") // counted BEFORE the deletion
    private long finalWarningBefore;

    @Scheduled(initialDelayString = "${app.pending.initial-delay:PT2M}",
            fixedDelayString = "${app.pending.check-interval:PT6H}")
    public void run() {
        ChronoUnit unit = unit();
        Instant now = Instant.now();
        int deleted = deleteExpired(now, unit);
        int finals = sendFinalWarnings(now, unit);
        int firsts = sendFirstWarnings(now, unit);
        log.info("Pending accounts check (unit {}): {} deleted, {} final warning(s) sent, {} reminder(s) sent",
                unit, deleted, finals, firsts);
    }

    private int deleteExpired(Instant now, ChronoUnit unit) {
        Instant limit = now.minus(deleteAfter, unit);
        int count = 0;
        for (User user : userRepo.findAllByAccountStatusAndStatusChangedAtBefore(AccountStatus.PENDING, limit)) {
            try {
                userService.deleteUser(user.getId());
                log.info("Deleted the pending account '{}' (never activated)", user.getAccountName());
                count++;
            } catch (RuntimeException e) {
                log.error("Could not delete the pending account '{}'", user.getAccountName(), e);
            }
        }
        return count;
    }

    // The final warning also covers the first one: nobody gets both emails on the same day
    private int sendFinalWarnings(Instant now, ChronoUnit unit) {
        Instant limit = now.minus(deleteAfter - finalWarningBefore, unit);
        int count = 0;
        for (User user : userRepo.findAllByAccountStatusAndStatusChangedAtBeforeAndFinalWarningSentAtIsNull(
                AccountStatus.PENDING, limit)) {
            if (user.getEmail() == null) {
                continue;
            }
            try {
                emailService.sendPendingFinalWarningEmail(user.getEmail(), user.getName(), deletionDate(user, unit));
                markWarningSent(user.getId(), true);
                count++;
            } catch (MailException e) {
                log.error("Could not send the final warning email (it will be tried again later)", e);
            }
        }
        return count;
    }

    private int sendFirstWarnings(Instant now, ChronoUnit unit) {
        Instant limit = now.minus(firstWarningAfter, unit);
        int count = 0;
        for (User user : userRepo
                .findAllByAccountStatusAndStatusChangedAtBeforeAndFirstWarningSentAtIsNullAndFinalWarningSentAtIsNull(
                        AccountStatus.PENDING, limit)) {
            if (user.getEmail() == null) {
                continue;
            }
            try {
                emailService.sendPendingReminderEmail(user.getEmail(), user.getName(), deletionDate(user, unit));
                markWarningSent(user.getId(), false);
                count++;
            } catch (MailException e) {
                log.error("Could not send the reminder email (it will be tried again later)", e);
            }
        }
        return count;
    }

    // Reloads the account first: an admin may have activated it in the meantime
    private void markWarningSent(Long userId, boolean finalWarning) {
        userRepo.findById(userId)
                .filter(u -> u.getAccountStatus() == AccountStatus.PENDING)
                .ifPresent(u -> {
                    Instant now = Instant.now();
                    if (u.getFirstWarningSentAt() == null) {
                        u.setFirstWarningSentAt(now);
                    }
                    if (finalWarning) {
                        u.setFinalWarningSentAt(now);
                    }
                    userRepo.save(u);
                });
    }

    private LocalDate deletionDate(User user, ChronoUnit unit) {
        return user.getStatusChangedAt().plus(deleteAfter, unit).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private ChronoUnit unit() {
        try {
            ChronoUnit unit = ChronoUnit.valueOf(unitName.trim().toUpperCase());
            if (unit == ChronoUnit.DAYS || unit == ChronoUnit.HOURS || unit == ChronoUnit.MINUTES) {
                return unit;
            }
        } catch (IllegalArgumentException ignored) {
            // falls through to the warning below
        }
        log.warn("app.pending.unit must be DAYS, HOURS or MINUTES (got '{}'): using DAYS", unitName);
        return ChronoUnit.DAYS;
    }
}
