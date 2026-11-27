package com.example.education_platform.Repo;

import com.example.education_platform.Model.RegistrationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface RegistrationTokenRepo extends JpaRepository<RegistrationToken, Long> {
    Optional<RegistrationToken> findByTokenHash(String tokenHash);
    void deleteByEmail(String email);
    long deleteByExpiresAtBefore(Instant moment);
}
