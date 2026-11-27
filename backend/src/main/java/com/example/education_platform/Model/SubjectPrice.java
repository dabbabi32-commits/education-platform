package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

// The price of one month of a subject. The currency is a setting (app.currency).
@Entity
@Table(name = "subject_prices")
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SubjectPrice {

    @Id
    @Enumerated(EnumType.STRING)
    Subject subject;

    @Column(precision = 10, scale = 2)
    BigDecimal amount;
}
