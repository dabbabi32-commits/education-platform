package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

// A pending sign-up: exists from the moment the email is sent until the account is created.
// No User row exists until the person has proven they own the email address.
@Entity
@Table(name = "registration_tokens")
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RegistrationToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    // SHA-256 of the token that was emailed. The raw token is never stored.
    @Column(nullable = false, unique = true, length = 64)
    String tokenHash;

    @Column(nullable = false)
    String name;

    @Column(nullable = false)
    String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Role role;

    @Column(nullable = false)
    Instant expiresAt;
}
