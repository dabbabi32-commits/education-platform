package com.example.education_platform.Repo;

import com.example.education_platform.Model.AccountStatus;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepo extends JpaRepository<User, Long> {
    Optional<User> findByAccountName(String accountName);
    boolean existsByAccountName(String accountName);
    boolean existsByEmail(String email);

    // Locks the row until the end of the transaction: two linkings of the same parent run one after the other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);
    List<User> findAllByRole(Role role);
    List<User> findAllByRoleAndAccountStatus(Role role, AccountStatus status);
    List<User> findAllByGradesContaining(Grade grade);
    List<User> findAllBySubjectsContaining(Subject subject);

    // The admin "Users" page: both filters are optional. Most recent changes first.
    @Query("select u from User u where (:role is null or u.role = :role) "
            + "and (:status is null or u.accountStatus = :status) "
            + "order by u.statusChangedAt desc, u.id desc")
    List<User> search(@Param("role") Role role, @Param("status") AccountStatus status);

    // For PendingAccountJob: students still waiting after a given moment
    List<User> findAllByAccountStatusAndStatusChangedAtBefore(AccountStatus status, Instant moment);

    List<User> findAllByAccountStatusAndStatusChangedAtBeforeAndFinalWarningSentAtIsNull(
            AccountStatus status, Instant moment);

    List<User> findAllByAccountStatusAndStatusChangedAtBeforeAndFirstWarningSentAtIsNullAndFinalWarningSentAtIsNull(
            AccountStatus status, Instant moment);
}
