package com.example.education_platform.Service;

import com.example.education_platform.Model.AccountStatus;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;

import java.util.List;
import java.util.Optional;

public interface UserService {
    User createUser(User user);

    // Admin: fixes the details of an account (for example a mistake made while signing up).
    // Never the password and never the role. grade is for students.
    User updateProfile(User admin, Long id, String name, String accountName, String email, String phoneNumber, Grade grade);

    // The person turns the emails about their subscriptions on or off
    User updateSettings(Long userId, boolean emailNotifications);

    // Throws IllegalArgumentException if the new password equals the current one
    void changePassword(Long userId, String newRawPassword);

    // True if rawPassword is the password that was replaced during the last few days
    boolean isRecentlyReplacedPassword(String accountName, String rawPassword);

    // Both filters are optional
    List<User> search(Role role, AccountStatus status);

    Optional<User> getUserById(Long id);
    Optional<User> getUserByAccountName(String accountName);
    void deleteUser(Long id);
    List<User> getAllUsers();
    List<User> getAllUsersByRole(Role role);
    List<User> getStudents();
    List<User> getTeachers();
    List<User> getUsersByGrade(Grade grade);
    List<User> getUsersBySubject(Subject subject);
}
