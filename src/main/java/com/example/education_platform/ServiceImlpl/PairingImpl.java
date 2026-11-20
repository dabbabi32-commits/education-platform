package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.DTO.Dtos.ChapterProgress;
import com.example.education_platform.DTO.Dtos.ChildProgress;
import com.example.education_platform.DTO.Dtos.LinkedAccountResponse;
import com.example.education_platform.DTO.Dtos.PairingPreview;
import com.example.education_platform.Model.PairingCode;
import com.example.education_platform.Model.ParentLink;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.PairingCodeRepo;
import com.example.education_platform.Repo.ParentLinkRepo;
import com.example.education_platform.Repo.UserRepo;
import com.example.education_platform.Repo.VideoWatchRepo;
import com.example.education_platform.Service.EmailService;
import com.example.education_platform.Service.InvalidPairingCodeException;
import com.example.education_platform.Service.TooManyAttemptsException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

// Links a parent with a student, with one code and a confirmation:
//   1. one of them creates a code (shown as text or as a QR code),
//   2. the other one enters it, sees who owns it and confirms.
// Both agreed: the first by creating the code, the second by confirming.
@Slf4j
@Service
@RequiredArgsConstructor
public class PairingImpl {

    public static final int MAX_STUDENTS_PER_PARENT = 4;

    // No 0/O and no 1/I: easy to read and to type
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    public record Code(String code, Instant expiresAt) {}

    private final PairingCodeRepo codeRepo;
    private final ParentLinkRepo linkRepo;
    private final UserRepo userRepo;
    private final VideoWatchRepo watchRepo;
    private final VideoImpl videoImpl;
    private final EmailService emailService;

    @Value("${app.pairing.code-minutes:10}")
    private long codeMinutes;

    @Value("${app.pairing.max-attempts:5}")
    private int maxAttempts;

    @Value("${app.pairing.lock-minutes:15}")
    private long lockMinutes;

    // ---- creating a code ----

    @Transactional
    public Code createCode(User owner) {
        requireStudentOrParent(owner);
        requireRoom(owner); // no point in showing a code if this account cannot link with anyone more

        codeRepo.deleteByOwnerId(owner.getId()); // only the newest code of an account works

        String raw;
        String hash;
        do {
            raw = generateCode();
            hash = hash(raw);
        } while (codeRepo.findByCodeHash(hash).isPresent());

        Instant expiresAt = Instant.now().plus(codeMinutes, ChronoUnit.MINUTES);
        PairingCode code = new PairingCode();
        code.setCodeHash(hash);
        code.setOwnerId(owner.getId());
        code.setExpiresAt(expiresAt);
        codeRepo.save(code);

        return new Code(raw.substring(0, 4) + "-" + raw.substring(4), expiresAt);
    }

    // ---- using a code ----

    // Shows who owns the code, without linking anything yet.
    // noRollbackFor: a wrong code must keep its count of wrong tries.
    @Transactional(noRollbackFor = InvalidPairingCodeException.class)
    public PairingPreview preview(User actor, String rawCode) {
        requireStudentOrParent(actor);
        PairingCode code = findValidCode(actor, rawCode);
        User owner = userRepo.findById(code.getOwnerId()).orElseThrow(InvalidPairingCodeException::new);
        requireCompatible(actor, owner);
        requireRoom(actor);
        requireRoom(owner);

        return new PairingPreview(owner.getName(), owner.getRole(), gradeOf(owner),
                owner.getEmail() == null ? null : PasswordResetImpl.mask(owner.getEmail()));
    }

    @Transactional(noRollbackFor = InvalidPairingCodeException.class)
    public LinkedAccountResponse confirm(User actor, String rawCode) {
        requireStudentOrParent(actor);
        PairingCode code = findValidCode(actor, rawCode);
        User owner = userRepo.findById(code.getOwnerId()).orElseThrow(InvalidPairingCodeException::new);
        requireCompatible(actor, owner);

        User parent = actor.getRole() == Role.PARENT ? actor : owner;
        User student = actor.getRole() == Role.STUDENT ? actor : owner;

        // Two linkings of the same parent at the same moment must not go over the limit
        userRepo.findByIdForUpdate(parent.getId());
        if (linkRepo.existsByStudentId(student.getId())) {
            throw new IllegalArgumentException("This student is already linked with a parent");
        }
        if (linkRepo.countByParentId(parent.getId()) >= MAX_STUDENTS_PER_PARENT) {
            throw new IllegalArgumentException("This parent already has " + MAX_STUDENTS_PER_PARENT
                    + " students linked, which is the maximum");
        }

        ParentLink link = new ParentLink();
        link.setParentId(parent.getId());
        link.setStudentId(student.getId());
        link.setCreatedAt(Instant.now());
        linkRepo.save(link);

        codeRepo.delete(code); // a code works once
        codeRepo.deleteByOwnerId(student.getId()); // the student has a parent now: their own code is useless

        notifyLinked(parent, student.getName(), "student");
        notifyLinked(student, parent.getName(), "parent");

        return toLinked(link, owner);
    }

    // ---- who is linked ----

    @Transactional(readOnly = true)
    public List<LinkedAccountResponse> list(User account) {
        List<LinkedAccountResponse> result = new ArrayList<>();
        if (account.getRole() == Role.STUDENT) {
            linkRepo.findByStudentId(account.getId()).ifPresent(link ->
                    userRepo.findById(link.getParentId()).ifPresent(parent -> result.add(toLinked(link, parent))));
        } else {
            for (ParentLink link : linkRepo.findAllByParentIdOrderByCreatedAtAsc(account.getId())) {
                userRepo.findById(link.getStudentId()).ifPresent(student -> result.add(toLinked(link, student)));
            }
        }
        return result;
    }

    // The parent, the student or an admin can undo a link
    @Transactional
    public void unlink(User actor, Long linkId) {
        ParentLink link = linkRepo.findById(linkId)
                .orElseThrow(() -> new NoSuchElementException("Link not found"));
        boolean involved = actor.getId().equals(link.getParentId()) || actor.getId().equals(link.getStudentId());
        if (actor.getRole() != Role.ADMIN && !involved) {
            throw new NoSuchElementException("Link not found"); // same answer: no hint that it exists
        }
        linkRepo.delete(link);
    }

    // ---- what a parent sees about the children ----

    // Counts only: how many videos of each chapter were watched. Never the titles, never the video itself.
    @Transactional(readOnly = true)
    public List<ChildProgress> children(User parent) {
        List<ChildProgress> result = new ArrayList<>();
        for (ParentLink link : linkRepo.findAllByParentIdOrderByCreatedAtAsc(parent.getId())) {
            User child = userRepo.findById(link.getStudentId()).orElse(null);
            if (child == null) {
                continue;
            }
            Set<Long> watched = videoImpl.watchedIds(child.getId());
            List<ChapterProgress> chapters = videoImpl.library(child, null, null).chapters().stream()
                    .map(group -> new ChapterProgress(
                            group.chapter().getId(),
                            group.chapter().getName(),
                            group.chapter().getSubject(),
                            group.videos().size(),
                            (int) group.videos().stream().filter(v -> watched.contains(v.getId())).count()))
                    .toList();
            int total = chapters.stream().mapToInt(ChapterProgress::totalVideos).sum();
            int done = chapters.stream().mapToInt(ChapterProgress::watchedVideos).sum();
            result.add(new ChildProgress(child.getId(), child.getName(), VideoImpl.studentGrade(child),
                    child.getAccountStatus(), total, done, watchRepo.lastWatchedAt(child.getId()), chapters));
        }
        return result;
    }

    // ---- helpers ----

    // Finds the code, counting the wrong tries: too many wrong ones lock the pairing of this account for a while
    private PairingCode findValidCode(User actor, String rawCode) {
        User account = userRepo.findById(actor.getId()).orElseThrow(InvalidPairingCodeException::new);
        Instant now = Instant.now();

        if (account.getPairingLockedUntil() != null && account.getPairingLockedUntil().isAfter(now)) {
            long minutes = Duration.between(now, account.getPairingLockedUntil()).toMinutes() + 1;
            throw new TooManyAttemptsException("Too many wrong codes. Try again in " + minutes + " minute(s).");
        }

        String normalized = normalize(rawCode);
        Optional<PairingCode> found = normalized.isEmpty()
                ? Optional.empty()
                : codeRepo.findByCodeHash(hash(normalized)).filter(c -> c.getExpiresAt().isAfter(now));

        if (found.isPresent()) {
            if (account.getPairingFailedAttempts() != 0) {
                account.setPairingFailedAttempts(0);
                userRepo.save(account);
            }
            return found.get();
        }

        int failures = account.getPairingFailedAttempts() + 1;
        if (failures >= maxAttempts) {
            account.setPairingFailedAttempts(0);
            account.setPairingLockedUntil(now.plus(lockMinutes, ChronoUnit.MINUTES));
        } else {
            account.setPairingFailedAttempts(failures);
        }
        userRepo.save(account);
        throw new InvalidPairingCodeException();
    }

    private void requireStudentOrParent(User account) {
        if (account.getRole() != Role.STUDENT && account.getRole() != Role.PARENT) {
            throw new IllegalArgumentException("Only parent and student accounts can be linked");
        }
    }

    private void requireCompatible(User actor, User owner) {
        if (actor.getId().equals(owner.getId())) {
            throw new IllegalArgumentException("You cannot use your own code");
        }
        boolean parentAndStudent = (actor.getRole() == Role.PARENT && owner.getRole() == Role.STUDENT)
                || (actor.getRole() == Role.STUDENT && owner.getRole() == Role.PARENT);
        if (!parentAndStudent) {
            throw new IllegalArgumentException("A parent can only be linked with a student, and a student with a parent");
        }
    }

    // One parent per student, at most 4 students per parent
    private void requireRoom(User account) {
        if (account.getRole() == Role.STUDENT && linkRepo.existsByStudentId(account.getId())) {
            throw new IllegalArgumentException(
                    "This student is already linked with a parent. Unlink first to link another one.");
        }
        if (account.getRole() == Role.PARENT && linkRepo.countByParentId(account.getId()) >= MAX_STUDENTS_PER_PARENT) {
            throw new IllegalArgumentException("This parent already has " + MAX_STUDENTS_PER_PARENT
                    + " students linked, which is the maximum.");
        }
    }

    private LinkedAccountResponse toLinked(ParentLink link, User other) {
        return new LinkedAccountResponse(link.getId(), other.getId(), other.getName(), other.getRole(),
                gradeOf(other), link.getCreatedAt());
    }

    private com.example.education_platform.Model.Grade gradeOf(User account) {
        return account.getRole() == Role.STUDENT ? VideoImpl.studentGrade(account) : null;
    }

    private void notifyLinked(User to, String otherName, String otherRole) {
        if (to.getEmail() == null) {
            return;
        }
        try {
            emailService.sendPairingNotificationEmail(to.getEmail(), to.getName(), otherName, otherRole);
        } catch (MailException e) {
            log.error("Could not send the linking notification email", e); // the link itself is done
        }
    }

    private static String generateCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }

    // "abcd-efgh" and " ABCD EFGH " are the same code
    private static String normalize(String input) {
        return input == null ? "" : input.replaceAll("[\\s-]", "").toUpperCase();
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
