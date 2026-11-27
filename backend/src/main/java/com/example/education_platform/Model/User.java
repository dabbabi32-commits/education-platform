package com.example.education_platform.Model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "users") // "user" is a reserved word in several databases
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    String name;

    // The login identifier
    @Column(nullable = false, unique = true)
    String accountName;

    // Used for the registration email. Optional because admin-created accounts may have none.
    @Column(unique = true)
    String email;

    // Optional. Entered by the person themselves when they finish creating the account.
    @Column(length = 20)
    String phoneNumber;

    // BCrypt hash of the password that was replaced last. Only used to tell someone who types their
    // old password that it was changed recently (instead of a plain "wrong password").
    @Column(length = 100)
    String previousPasswordHash;

    // When the password was last changed. Sessions (JWTs) issued before this moment stop working.
    Instant passwordChangedAt;

    // The column has its own default so the students that already exist stay ACTIVE when it is added
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20) not null default 'ACTIVE'")
    AccountStatus accountStatus = AccountStatus.ACTIVE;

    // When the status last changed. For a pending student: when they signed up (starts the 2 month countdown).
    Instant statusChangedAt;

    // The two emails sent to a student who stays pending (see PendingAccountJob)
    Instant firstWarningSentAt;
    Instant finalWarningSentAt;

    // Pairing codes: wrong tries are counted, and too many wrong ones lock the pairing for a while
    @Column(columnDefinition = "int not null default 0")
    int pairingFailedAttempts;
    Instant pairingLockedUntil;

    // The student can turn off the emails about their subscriptions (Settings page). Important emails
    // (registration, password reset, linking, warnings before an account is deleted) are always sent.
    @Column(nullable = false, columnDefinition = "bit(1) not null default 1")
    boolean emailNotifications = true;

    // BCrypt hash, never the raw password
    @Column(nullable = false)
    String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Role role;

    // Sets (not Lists): two EAGER Lists on one entity throw MultipleBagFetchException
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_grades", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "grade")
    Set<Grade> grades = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_subjects", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "subject")
    Set<Subject> subjects = new HashSet<>();

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    // Must be the login identifier (accountName), not the display name
    @Override
    public String getUsername() {
        return accountName;
    }

    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }

    // No custom toString: the old one printed the password
}
