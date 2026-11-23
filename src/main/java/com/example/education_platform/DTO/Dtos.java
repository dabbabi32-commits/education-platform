package com.example.education_platform.DTO;

import com.example.education_platform.Model.AccountStatus;
import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Model.Video;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Request/response objects. The entity is never exposed directly, so the password hash
// can't leak and clients can't set fields (like role or id) they shouldn't control.
public final class Dtos {
    private Dtos() {}

    // ---- public sign-up flow ----

    // Step 1: name + email (+ STUDENT or PARENT)
    public record RegistrationStartRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull Role role) {}

    // What the page needs to greet the person before they fill in step 2
    public record RegistrationInfo(String name, String email, Role role) {}

    // Step 2: account name + password. No password rules for now.
    public record CompleteRegistrationRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 3, max = 30) String accountName,
            @NotBlank String password,
            // Optional: digits and spaces with an optional leading +
            @Pattern(regexp = "^$|^\\+?[0-9 ]{6,20}$",
                    message = "phone number can only contain digits, spaces and an optional leading +")
            String phoneNumber,
            // Required for students (GRADE_7, GRADE_8 or GRADE_9). Ignored for the other roles.
            Grade grade) {}

    public record MessageResponse(String message) {}

    // ---- admin invites a TEACHER or another ADMIN: they finish the account themselves ----

    public record InviteRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull Role role) {}

    // ---- forgot password ----

    // Step 1: the account name; the answer is a masked email such as *****abc@gmail.com
    public record PasswordHintRequest(@NotBlank String accountName) {}

    public record PasswordHintResponse(String maskedEmail) {}

    // Step 2: account name + the full email used when the account was created
    public record ForgotPasswordRequest(
            @NotBlank String accountName,
            @NotBlank @Email String email) {}

    public record ResetInfoResponse(String accountName) {}

    // Step 3: the link's token + the new password (no password rules for now)
    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank String newPassword) {}

    // ---- videos ----

    // The "metadata" part of the multipart upload (the video file is the other part)
    public record CreateVideoRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String description,
            @NotNull Subject subject,
            @NotNull Grade grade,
            // Required unless the subject is OTHER
            Long chapterId) {}

    public record VideoSummary(Long id, String title) {}

    // watched / locked / blockedBy are about the person asking. A student can only watch a video of a chapter
    // after watching all the videos before it in that chapter: blockedBy lists the ones not watched yet.
    // For students, uploaderId, uploaderName and sizeBytes are null: the server does not send them at all.
    public record VideoResponse(
            Long id,
            String title,
            String description,
            Subject subject,
            Grade grade,
            Long chapterId,
            String chapterName,
            Long uploaderId,
            String uploaderName,
            boolean watched,
            boolean locked,
            List<VideoSummary> blockedBy,
            Long sizeBytes,
            Instant createdAt) {

        public static VideoResponse from(Video v, boolean student, boolean watched, List<VideoSummary> blockedBy) {
            Chapter chapter = v.getChapter();
            return new VideoResponse(v.getId(), v.getTitle(), v.getDescription(), v.getSubject(), v.getGrade(),
                    chapter == null ? null : chapter.getId(), chapter == null ? null : chapter.getName(),
                    student ? null : v.getUploader().getId(),
                    student ? null : v.getUploader().getName(),
                    watched, !blockedBy.isEmpty(), blockedBy,
                    student ? null : Long.valueOf(v.getSizeBytes()),
                    v.getCreatedAt());
        }
    }

    // The token goes in the video link: .../videos/{id}/stream?token=...
    public record PlaybackResponse(String token, Instant expiresAt) {}

    // ---- chapters ----

    public record CreateChapterRequest(
            @NotBlank @Size(max = 150) String name,
            @NotNull Subject subject,
            @NotNull Grade grade) {}

    // unspecified = the chapter where videos wait that are not in a chapter yet (or are outdated)
    public record ChapterResponse(Long id, String name, Subject subject, Grade grade, int position, boolean unspecified) {
        public static ChapterResponse from(Chapter c) {
            return new ChapterResponse(c.getId(), c.getName(), c.getSubject(), c.getGrade(), c.getPosition(),
                    c.isUnspecified());
        }
    }

    // A chapter and the videos in it: what one entry of the sidebar needs
    public record ChapterWithVideos(
            Long id,
            String name,
            Subject subject,
            Grade grade,
            int position,
            boolean unspecified,
            List<VideoResponse> videos) {}

    // The whole sidebar in one answer. otherVideos = videos without a chapter (subject OTHER).
    public record LibraryResponse(List<ChapterWithVideos> chapters, List<VideoResponse> otherVideos) {}

    // ---- parent - student pairing ----

    public record PairingCodeRequest(@NotBlank String code) {}

    // code looks like ABCD-EFGH
    public record PairingCodeResponse(String code, Instant expiresAt) {}

    // What the other person sees before confirming: who owns the code
    public record PairingPreview(String ownerName, Role ownerRole, Grade ownerGrade, String ownerEmailHint) {}

    public record LinkedAccountResponse(Long linkId, Long accountId, String name, Role role, Grade grade, Instant linkedAt) {}

    // What a parent sees about a child: counts only, never the titles of the videos
    public record ChapterProgress(Long chapterId, String name, Subject subject, int totalVideos, int watchedVideos) {}

    public record ChildProgress(
            Long studentId,
            String name,
            Grade grade,
            AccountStatus accountStatus,
            int totalVideos,
            int watchedVideos,
            Instant lastWatchedAt,
            List<ChapterProgress> chapters) {}

    // ---- organizing the courses (admin) ----

    public record RenameChapterRequest(@NotBlank @Size(max = 150) String name) {}

    public record UpdateVideoRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String description) {}

    // One chapter and the videos in it, in order
    public record ChapterArrangement(@NotNull Long chapterId, @NotNull List<Long> videoIds) {}

    // Everything the page shows for ONE subject and grade: the chapters in order (the Unspecified one included),
    // each with its videos in order
    public record ArrangementRequest(
            @NotNull Subject subject,
            @NotNull Grade grade,
            @NotEmpty List<@Valid ChapterArrangement> chapters) {}

    public record ArrangementResult(boolean changed, String summary) {}

    public record ChangeLogEntry(Long id, Instant createdAt, String actorName, String description) {}

    // ---- subscriptions (one per student and subject) ----

    // state: ACTIVE, EXPIRING_SOON (4 days or fewer left), EXPIRED or NONE (never subscribed).
    // lastDay = last day with access. daysLeft counts today. daysSinceEnd is only set when EXPIRED.
    public record SubscriptionInfoResponse(
            Long id,
            Subject subject,
            String state,
            LocalDate lastDay,
            Integer daysLeft,
            Integer daysSinceEnd) {}

    public record GrantSubscriptionRequest(
            @NotNull Long studentId,
            @NotNull Subject subject,
            @Min(1) @Max(12) int months) {}

    // ---- prices and offers ----

    // amount is the price of one month. null = not set yet.
    public record PriceInfo(Subject subject, BigDecimal amount) {}

    public record UpdatePriceRequest(
            @NotNull @DecimalMin("0.00") @Digits(integer = 7, fraction = 2) BigDecimal amount) {}

    public record OfferRequest(
            @NotBlank @Size(max = 100) String title,
            @Size(max = 500) String description,
            boolean active) {}

    public record OfferResponse(Long id, String title, String description, boolean active) {}

    public record PricesResponse(String currency, List<PriceInfo> prices, List<OfferResponse> offers) {}

    // ---- the admin fixes an account (never the password, never the role) ----

    public record AdminEditUserRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(min = 3, max = 30) String accountName,
            @Email @Size(max = 254) String email,
            @Pattern(regexp = "^$|^\\+?[0-9 ]{6,20}$",
                    message = "phone number can only contain digits, spaces and an optional leading +")
            String phoneNumber,
            // Required for a student (GRADE_7, GRADE_8 or GRADE_9). Ignored for the other roles.
            Grade grade) {}

    // ---- settings of the person who is logged in ----

    public record SettingsRequest(@NotNull Boolean emailNotifications) {}

    // ---- admin: create a user directly (POST /api/users) ----

    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank String accountName,
            @NotBlank String password,
            @Email String email,
            Role role,
            Set<Grade> grades,
            Set<Subject> subjects) {

        public User toUser(Role effectiveRole) {
            User u = new User();
            u.setName(name);
            u.setAccountName(accountName);
            u.setPassword(password);
            u.setEmail(email);
            u.setRole(effectiveRole);
            u.setGrades(grades == null ? new HashSet<>() : new HashSet<>(grades));
            u.setSubjects(subjects == null ? new HashSet<>() : new HashSet<>(subjects));
            return u;
        }
    }

    public record LoginRequest(
            @NotBlank String accountName,
            @NotBlank String password) {}

    public record UserResponse(
            Long id,
            String name,
            String accountName,
            String email,
            String phoneNumber,
            Role role,
            Set<Grade> grades,
            Set<Subject> subjects,
            AccountStatus accountStatus,
            Instant statusChangedAt,
            boolean emailNotifications) {

        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getAccountName(), u.getEmail(), u.getPhoneNumber(),
                    u.getRole(), new HashSet<>(u.getGrades()), new HashSet<>(u.getSubjects()),
                    u.getAccountStatus(), u.getStatusChangedAt(), u.isEmailNotifications());
        }
    }

    public record AuthResponse(String token, UserResponse user) {}
}
