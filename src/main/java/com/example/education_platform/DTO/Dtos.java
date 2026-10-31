package com.example.education_platform.DTO;

import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Model.Video;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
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
            String phoneNumber) {}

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
            List<Long> prerequisiteIds) {}

    public record VideoSummary(Long id, String title) {}

    // watched / locked / missingPrerequisites are about the person asking (only students are ever locked)
    public record VideoResponse(
            Long id,
            String title,
            String description,
            Subject subject,
            Grade grade,
            Long uploaderId,
            String uploaderName,
            List<VideoSummary> prerequisites,
            boolean watched,
            boolean locked,
            List<VideoSummary> missingPrerequisites,
            long sizeBytes,
            Instant createdAt) {

        public static VideoResponse from(Video v, Set<Long> watchedIds, boolean enforcePrerequisites) {
            List<VideoSummary> prerequisites = v.getPrerequisites().stream()
                    .sorted(Comparator.comparing(Video::getTitle))
                    .map(p -> new VideoSummary(p.getId(), p.getTitle()))
                    .toList();
            List<VideoSummary> missing = enforcePrerequisites
                    ? prerequisites.stream().filter(p -> !watchedIds.contains(p.id())).toList()
                    : List.of();
            return new VideoResponse(v.getId(), v.getTitle(), v.getDescription(), v.getSubject(), v.getGrade(),
                    v.getUploader().getId(), v.getUploader().getName(), prerequisites,
                    watchedIds.contains(v.getId()), !missing.isEmpty(), missing,
                    v.getSizeBytes(), v.getCreatedAt());
        }
    }

    // The token goes in the video link: .../videos/{id}/stream?token=...
    public record PlaybackResponse(String token, Instant expiresAt) {}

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

    // Every field is optional: only the ones that are sent get changed
    public record UpdateUserRequest(
            String name,
            String password,
            Role role,
            Set<Grade> grades,
            Set<Subject> subjects) {

        public User toUser() {
            User u = new User();
            u.setName(name);
            u.setPassword(password);
            u.setRole(role);
            u.setGrades(grades);
            u.setSubjects(subjects);
            return u;
        }
    }

    public record UserResponse(
            Long id,
            String name,
            String accountName,
            String email,
            String phoneNumber,
            Role role,
            Set<Grade> grades,
            Set<Subject> subjects) {

        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getAccountName(), u.getEmail(), u.getPhoneNumber(),
                    u.getRole(), new HashSet<>(u.getGrades()), new HashSet<>(u.getSubjects()));
        }
    }

    public record AuthResponse(String token, UserResponse user) {}
}
