package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

// A code one account shows (as text or as a QR code) so that the other account can link with it.
@Entity
@Table(name = "pairing_codes")
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PairingCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    // SHA-256 of the code. The code itself is never stored.
    @Column(nullable = false, unique = true, length = 64)
    String codeHash;

    @Column(nullable = false)
    Long ownerId;

    @Column(nullable = false)
    Instant expiresAt;
}
