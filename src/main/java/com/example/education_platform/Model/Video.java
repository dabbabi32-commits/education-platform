package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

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

    // The teacher or admin who uploaded it
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploader_id", nullable = false)
    User uploader;

    // Videos a student must have watched before this one unlocks
    @ManyToMany
    @JoinTable(name = "video_prerequisites",
            joinColumns = @JoinColumn(name = "video_id"),
            inverseJoinColumns = @JoinColumn(name = "prerequisite_id"))
    Set<Video> prerequisites = new HashSet<>();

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
