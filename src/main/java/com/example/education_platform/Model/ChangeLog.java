package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Entity
@Table(name = "change_logs")
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ChangeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    Instant createdAt;

    @Column(nullable = false)
    String actorName;

    // Which part of the courses it is about (null if it is about no particular one)
    @Enumerated(EnumType.STRING)
    Subject subject;

    @Enumerated(EnumType.STRING)
    Grade grade;

    @Column(nullable = false, length = 2000)
    String description;
}
