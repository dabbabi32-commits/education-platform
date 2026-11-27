package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

// A chapter belongs to ONE subject (never OTHER) and ONE grade (never ALL), for example
// "Algebra basics" in Math for Grade 7. Position is its place in the list of that subject and grade.
//
// Every subject and grade also has one "Unspecified" chapter (unspecified = true): a parking place for videos
// that are outdated or not placed in a chapter yet. It is always last, cannot be renamed, deleted or moved,
// and students do not see it.
@Entity
@Table(name = "chapters",
        uniqueConstraints = @UniqueConstraint(columnNames = {"subject", "grade", "name"}))
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Chapter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 150)
    String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Subject subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Grade grade;

    @Column(nullable = false)
    int position;

    // The column has its own default so the chapters that already exist stay normal chapters
    @Column(nullable = false, columnDefinition = "bit(1) not null default 0")
    boolean unspecified;

    @Column(nullable = false)
    Instant createdAt;
}
