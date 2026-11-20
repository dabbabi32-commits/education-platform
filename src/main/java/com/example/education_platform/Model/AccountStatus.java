package com.example.education_platform.Model;

// PENDING:  a student who signed up and waits for an admin (the default for new students)
// ACTIVE:   full access
// DISABLED: a student whose subscription is over
// Only students are ever PENDING or DISABLED. Everyone else stays ACTIVE.
public enum AccountStatus {
    PENDING,
    ACTIVE,
    DISABLED
}
