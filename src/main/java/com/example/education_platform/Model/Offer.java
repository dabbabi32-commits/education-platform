package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

// A promotion shown in the banner and on the prices page, for example "Math + Physics: 2 months for the price of 1"
@Entity
@Table(name = "offers")
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Offer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 100)
    String title;

    @Column(nullable = false, length = 500)
    String description = "";

    // Only active offers are shown to the students and the parents
    @Column(nullable = false)
    boolean active;

    @Column(nullable = false)
    Instant createdAt;
}
