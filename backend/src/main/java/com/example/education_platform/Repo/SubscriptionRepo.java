package com.example.education_platform.Repo;

import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriptionRepo extends JpaRepository<Subscription, Long> {
    List<Subscription> findAllByStudentId(Long studentId);
    Optional<Subscription> findByStudentIdAndSubject(Long studentId, Subject subject);

    // Ending soon and no reminder sent yet: expiresOn between two dates (both included)
    List<Subscription> findAllByExpiresOnBetweenAndReminderSentAtIsNull(LocalDate from, LocalDate to);

    // Already over and no "ended" email sent yet
    List<Subscription> findAllByExpiresOnLessThanEqualAndExpiredEmailSentAtIsNull(LocalDate date);

    void deleteByStudentId(Long studentId);
}
