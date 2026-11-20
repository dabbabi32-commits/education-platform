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
    User updateUser(Long id, User changes);

    // Throws IllegalArgumentException if the new password equals the current one
    void changePassword(Long userId, String newRawPassword);

    // True if rawPassword is the password that was replaced during the last few days
    boolean isRecentlyReplacedPassword(String accountName, String rawPassword);

    // Admin: ACTIVE or DISABLED, for a student only. A student who becomes ACTIVE gets an email.
    User changeAccountStatus(Long id, AccountStatus status);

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
