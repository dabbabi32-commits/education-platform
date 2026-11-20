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

    @Column(nullable = false)
    Instant createdAt;
}
