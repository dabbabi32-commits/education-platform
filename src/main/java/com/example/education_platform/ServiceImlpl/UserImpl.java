package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.UserRepo;
import com.example.education_platform.Service.DuplicateAccountException;
import com.example.education_platform.Service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserImpl implements UserService {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public User createUser(User user) {
        if (userRepo.existsByAccountName(user.getAccountName())) {
            throw new DuplicateAccountException("An account named '" + user.getAccountName() + "' already exists");
        }
        if (user.getEmail() != null) {
            String email = user.getEmail().trim().toLowerCase();
            user.setEmail(email.isEmpty() ? null : email);
        }
        if (user.getEmail() != null && userRepo.existsByEmail(user.getEmail())) {
            throw new DuplicateAccountException("An account with this email already exists");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepo.save(user);
    }

    @Override
    @Transactional
    public User updateUser(Long id, User changes) {
        User existing = userRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("User " + id + " not found"));

        // accountName is the login identifier and is intentionally not updatable
        if (changes.getName() != null) existing.setName(changes.getName());
        if (changes.getRole() != null) existing.setRole(changes.getRole());
        if (changes.getGrades() != null) {
            existing.getGrades().clear();
            existing.getGrades().addAll(changes.getGrades());
        }
        if (changes.getSubjects() != null) {
            existing.getSubjects().clear();
            existing.getSubjects().addAll(changes.getSubjects());
        }
        if (changes.getPassword() != null && !changes.getPassword().isBlank()) {
            existing.setPassword(passwordEncoder.encode(changes.getPassword()));
        }
        return userRepo.save(existing);
    }

    @Override
    public Optional<User> getUserById(Long id) {
        return userRepo.findById(id);
    }

    @Override
    public Optional<User> getUserByAccountName(String accountName) {
        return userRepo.findByAccountName(accountName);
    }

    @Override
    public void deleteUser(Long id) {
        if (!userRepo.existsById(id)) {
            throw new NoSuchElementException("User " + id + " not found");
        }
        userRepo.deleteById(id);
    }

    @Override
    public List<User> getAllUsers() {
        return userRepo.findAll();
    }

    @Override
    public List<User> getAllUsersByRole(Role role) {
        return userRepo.findAllByRole(role);
    }

    @Override
    public List<User> getStudents() {
        return userRepo.findAllByRole(Role.STUDENT);
    }

    @Override
    public List<User> getTeachers() {
        return userRepo.findAllByRole(Role.TEACHER);
    }

    @Override
    public List<User> getUsersByGrade(Grade grade) {
        return userRepo.findAllByGradesContaining(grade);
    }

    @Override
    public List<User> getUsersBySubject(Subject subject) {
        return userRepo.findAllBySubjectsContaining(subject);
    }
}
