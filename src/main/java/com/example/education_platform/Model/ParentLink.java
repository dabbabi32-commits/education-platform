package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

// One row = "this parent is linked with this student". A student appears only once (one parent per student).
// A parent can appear up to 4 times, which the service checks while holding a lock on the parent.
@Entity
@Table(name = "parent_links",
        uniqueConstraints = @UniqueConstraint(columnNames = {"student_id"}))
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ParentLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "parent_id", nullable = false)
    Long parentId;

    @Column(name = "student_id", nullable = false)
    Long studentId;

    @Column(nullable = false)
    Instant createdAt;
}
