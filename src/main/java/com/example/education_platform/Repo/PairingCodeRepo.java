package com.example.education_platform.Repo;

import com.example.education_platform.Model.PairingCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface PairingCodeRepo extends JpaRepository<PairingCode, Long> {
    Optional<PairingCode> findByCodeHash(String codeHash);
    void deleteByOwnerId(Long ownerId);
    long deleteByExpiresAtBefore(Instant moment);
}
