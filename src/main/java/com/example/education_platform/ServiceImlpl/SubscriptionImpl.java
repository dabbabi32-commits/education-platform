package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.AccountStatus;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.Subscription;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.SubscriptionRepo;
import com.example.education_platform.Repo.UserRepo;
import com.example.education_platform.Service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

// Who can watch which subject, and until when.
//  - A subscription is for one subject and one student. The admin starts or renews it after the payment.
//  - One month = one calendar month. Renewing before the end adds the months AFTER the current end.
//  - In the last 4 days the student gets a banner and an email; when it ends, another email.
//  - The account status follows by itself: PENDING (never subscribed), ACTIVE (at least one subscription
//    running), DISABLED (they all ended).
@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionImpl {

    // The subjects that need a subscription. OTHER is open to everybody.
    public static final List<Subject> SUBJECTS = List.of(Subject.MATH, Subject.PHYSICS);

    // "Last 4 days": the banner and the reminder email start when 4 days (or fewer) are left
    public static final int EXPIRING_DAYS = 4;

    // state: ACTIVE, EXPIRING_SOON (4 days or fewer left), EXPIRED or NONE (never subscribed)
    public record Info(Long id, Subject subject, String state, LocalDate lastDay, Integer daysLeft, Integer daysSinceEnd) {}

    private final SubscriptionRepo repo;
    private final UserRepo userRepo;
    private final EmailService emailService;
    private final ChangeLogImpl changeLog;

    @Value("${app.timezone:Africa/Tunis}")
    private String zoneName;

    public LocalDate today() {
        return LocalDate.now(ZoneId.of(zoneName));
    }

    // ---- reading ----

    // The subjects a student can watch right now
    @Transactional(readOnly = true)
    public Set<Subject> activeSubjects(Long studentId) {
        LocalDate today = today();
        return repo.findAllByStudentId(studentId).stream()
                .filter(s -> s.getExpiresOn().isAfter(today))
                .map(Subscription::getSubject)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Subject.class)));
    }

    // One entry for each subject that needs a subscription, subscribed or not
    @Transactional(readOnly = true)
    public List<Info> infoFor(Long studentId) {
        LocalDate today = today();
        Map<Subject, Subscription> bySubject = new HashMap<>();
        for (Subscription s : repo.findAllByStudentId(studentId)) {
            bySubject.put(s.getSubject(), s);
        }
        return SUBJECTS.stream().map(subject -> {
            Subscription s = bySubject.get(subject);
            if (s == null) {
                return new Info(null, subject, "NONE", null, null, null);
            }
            LocalDate lastDay = s.getExpiresOn().minusDays(1);
            long daysLeft = ChronoUnit.DAYS.between(today, s.getExpiresOn()); // today counts
            if (daysLeft > 0) {
                String state = daysLeft <= EXPIRING_DAYS ? "EXPIRING_SOON" : "ACTIVE";
                return new Info(s.getId(), subject, state, lastDay, (int) daysLeft, null);
            }
            return new Info(s.getId(), subject, "EXPIRED", lastDay, null, (int) ChronoUnit.DAYS.between(lastDay, today));
        }).toList();
    }

    // ---- the admin starts, renews or cancels ----

    // Starts a subscription (or restarts an ended one) today, or renews a running one: the new months begin
    // when the current ones end, so renewing in advance loses nothing.
    @Transactional
    public List<Info> grant(User admin, Long studentId, Subject subject, int months) {
        User student = userRepo.findById(studentId)
                .orElseThrow(() -> new NoSuchElementException("User " + studentId + " not found"));
        if (student.getRole() != Role.STUDENT) {
            throw new IllegalArgumentException("Only students have subscriptions");
        }
        if (!SUBJECTS.contains(subject)) {
            throw new IllegalArgumentException("The subject " + subject + " is free: it needs no subscription");
        }
        if (months < 1 || months > 12) {
            throw new IllegalArgumentException("A subscription is granted for 1 to 12 months at a time");
        }

        LocalDate today = today();
        Subscription sub = repo.findByStudentIdAndSubject(studentId, subject).orElse(null);
        boolean wasRunning = sub != null && sub.getExpiresOn().isAfter(today);

        if (sub == null) {
            sub = new Subscription();
            sub.setStudentId(studentId);
            sub.setSubject(subject);
            sub.setStartedOn(today);
            sub.setExpiresOn(today.plusMonths(months));
        } else if (wasRunning) {
            sub.setExpiresOn(sub.getExpiresOn().plusMonths(months)); // in advance: after the current end
        } else {
            sub.setStartedOn(today);
            sub.setExpiresOn(today.plusMonths(months));
        }
        sub.setReminderSentAt(null);
        sub.setExpiredEmailSentAt(null);
        repo.save(sub);

        refreshStatus(student);
        changeLog.record(admin, subject, null, (wasRunning ? "Renewed " : "Started ") + months + " month(s) of "
                + label(subject) + " for " + student.getName() + ", until " + sub.getExpiresOn().minusDays(1));

        LocalDate lastDay = sub.getExpiresOn().minusDays(1);
        boolean renewed = wasRunning;
        sendIfAllowed(student, "subscription start/renewal email", (to) -> {
            if (renewed) {
                emailService.sendSubscriptionRenewedEmail(to, student.getName(), label(subject), lastDay);
            } else {
                emailService.sendSubscriptionStartedEmail(to, student.getName(), label(subject), lastDay);
            }
        });
        return infoFor(studentId);
    }

    // Ends a subscription now (for example one granted by mistake). No email.
    @Transactional
    public List<Info> cancel(User admin, Long subscriptionId) {
        Subscription sub = repo.findById(subscriptionId)
                .orElseThrow(() -> new NoSuchElementException("Subscription " + subscriptionId + " not found"));
        Long studentId = sub.getStudentId();
        repo.delete(sub);
        repo.flush();
        userRepo.findById(studentId).ifPresent(student -> {
            refreshStatus(student);
            changeLog.record(admin, sub.getSubject(), null,
                    "Cancelled the " + label(sub.getSubject()) + " subscription of " + student.getName());
        });
        return infoFor(studentId);
    }

    // ---- the daily checks (see SubscriptionJob) ----

    // Returns {reminders sent, "ended" emails sent}
    @Transactional
    public int[] runChecks() {
        LocalDate today = today();
        int reminders = 0;
        int ended = 0;

        // Ending in 4 days or fewer
        for (Subscription s : repo.findAllByExpiresOnBetweenAndReminderSentAtIsNull(
                today.plusDays(1), today.plusDays(EXPIRING_DAYS))) {
            User student = userRepo.findById(s.getStudentId()).orElse(null);
            if (student == null) {
                continue;
            }
            int daysLeft = (int) ChronoUnit.DAYS.between(today, s.getExpiresOn());
            LocalDate lastDay = s.getExpiresOn().minusDays(1);
            sendIfAllowed(student, "subscription reminder email",
                    (to) -> emailService.sendSubscriptionExpiringEmail(to, student.getName(), label(s.getSubject()), lastDay, daysLeft));
            s.setReminderSentAt(Instant.now()); // also when the student turned the emails off: no old email later
            reminders++;
        }

        // Over
        for (Subscription s : repo.findAllByExpiresOnLessThanEqualAndExpiredEmailSentAtIsNull(today)) {
            User student = userRepo.findById(s.getStudentId()).orElse(null);
            if (student == null) {
                continue;
            }
            LocalDate lastDay = s.getExpiresOn().minusDays(1);
            sendIfAllowed(student, "subscription ended email",
                    (to) -> emailService.sendSubscriptionExpiredEmail(to, student.getName(), label(s.getSubject()), lastDay));
            s.setExpiredEmailSentAt(Instant.now());
            ended++;
        }

        // Students whose last subscription ended become DISABLED
        for (User student : userRepo.findAllByRoleAndAccountStatus(Role.STUDENT, AccountStatus.ACTIVE)) {
            refreshStatus(student);
        }
        return new int[] {reminders, ended};
    }

    // ---- legacy accounts ----

    // Students activated before subscriptions existed have no subscription: give them one month of each subject
    // so they keep their access. Runs at every startup but only touches ACTIVE students with no subscription at all.
    @Transactional
    public int migrateLegacyActiveStudents() {
        LocalDate today = today();
        int count = 0;
        for (User student : userRepo.findAllByRoleAndAccountStatus(Role.STUDENT, AccountStatus.ACTIVE)) {
            if (!repo.findAllByStudentId(student.getId()).isEmpty()) {
                continue;
            }
            for (Subject subject : SUBJECTS) {
                Subscription s = new Subscription();
                s.setStudentId(student.getId());
                s.setSubject(subject);
                s.setStartedOn(today);
                s.setExpiresOn(today.plusMonths(1));
                repo.save(s);
            }
            count++;
        }
        return count;
    }

    // ---- helpers ----

    // PENDING = never subscribed, ACTIVE = at least one subscription running, DISABLED = they all ended
    private void refreshStatus(User student) {
        LocalDate today = today();
        boolean running = repo.findAllByStudentId(student.getId()).stream()
                .anyMatch(s -> s.getExpiresOn().isAfter(today));
        AccountStatus target;
        if (running) {
            target = AccountStatus.ACTIVE;
        } else if (student.getAccountStatus() == AccountStatus.PENDING) {
            target = AccountStatus.PENDING; // never subscribed: stays pending (and is deleted after 2 months)
        } else {
            target = AccountStatus.DISABLED;
        }
        if (student.getAccountStatus() != target) {
            student.setAccountStatus(target);
            student.setStatusChangedAt(Instant.now());
            student.setFirstWarningSentAt(null);
            student.setFinalWarningSentAt(null);
            userRepo.save(student);
        }
    }

    // Only if the student kept the emails on and has an email address. A failed email never undoes the change.
    private void sendIfAllowed(User student, String what, Consumer<String> sender) {
        if (!student.isEmailNotifications() || student.getEmail() == null) {
            return;
        }
        try {
            sender.accept(student.getEmail());
        } catch (MailException e) {
            log.error("Could not send the {}", what, e);
        }
    }

    private static String label(Subject subject) {
        String name = subject.name().toLowerCase();
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
}
