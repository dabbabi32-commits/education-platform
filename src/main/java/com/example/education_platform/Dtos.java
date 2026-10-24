package com.example.education_platform.DTO;

import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.HashSet;
import java.util.Set;

// Request/response objects. The entity is never exposed directly, so the password hash
// can't leak and clients can't set fields (like role or id) they shouldn't control.
public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank String accountName,
            @NotBlank @Size(min = 8, message = "password must be at least 8 characters") String password,
            Role role,
            Set<Grade> grades,
            Set<Subject> subjects) {

        public User toUser(Role effectiveRole) {
            User u = new User();
            u.setName(name);
            u.setAccountName(accountName);
            u.setPassword(password);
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
            @Size(min = 8, message = "password must be at least 8 characters") String password,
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
            Role role,
            Set<Grade> grades,
            Set<Subject> subjects) {

        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getAccountName(), u.getRole(),
                    new HashSet<>(u.getGrades()), new HashSet<>(u.getSubjects()));
        }
    }

    public record AuthResponse(String token, UserResponse user) {}
}