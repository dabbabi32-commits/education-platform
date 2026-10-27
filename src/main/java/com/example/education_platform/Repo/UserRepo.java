package com.example.education_platform.Repo;

import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepo extends JpaRepository<User, Long> {
    Optional<User> findByAccountName(String accountName);
    boolean existsByAccountName(String accountName);
    boolean existsByEmail(String email);
    List<User> findAllByRole(Role role);
    List<User> findAllByGradesContaining(Grade grade);
    List<User> findAllBySubjectsContaining(Subject subject);
}
