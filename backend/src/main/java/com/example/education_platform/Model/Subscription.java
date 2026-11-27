package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.time.LocalDate;

// One row = the access of ONE student to ONE subject (Math or Physics). The payment is made outside the app:
// an admin starts or renews the subscription, one or more months at a time.
// The subject OTHER needs no subscription: everybody can watch it.
@Entity
@Table(name = "subscriptions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "subject"}))
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "student_id", nullable = false)
    Long studentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Subject subject;

    // First day of the current run of months
    @Column(nullable = false)
    LocalDate startedOn;

    // The first day WITHOUT access. Access lasts until the day before. Renewing in advance adds
    // months after this date, so a month already paid is never lost.
    @Column(nullable = false)
    LocalDate expiresOn;

    // The "ends in 4 days" email and the "ended" email are sent once per run (renewing resets them)
    Instant reminderSentAt;
    Instant expiredEmailSentAt;
}
