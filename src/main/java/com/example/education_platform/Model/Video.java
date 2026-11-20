package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Entity
@Table(name = "videos")
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Video {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 200)
    String title;

    @Column(nullable = false, length = 2000)
    String description = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Subject subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Grade grade;

    // Required for every subject except OTHER. Then subject and grade are the chapter's.
    // Inside a chapter, the videos are watched in the order they were uploaded.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chapter_id")
    Chapter chapter;

    // The teacher or admin who uploaded it
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploader_id", nullable = false)
    User uploader;

    // Random name of the file on disk. The name chosen by the uploader is never used as a path.
    @Column(nullable = false, unique = true)
    String storedFileName;

    @Column(nullable = false)
    String contentType;

    @Column(nullable = false)
    long sizeBytes;

    @Column(nullable = false)
    Instant createdAt;
}
