package com.example.education_platform.Config;

import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.User;
import com.example.education_platform.Service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Public registration cannot create ADMIN accounts, so the first admin is seeded at startup.
// Set the environment variable APP_ADMIN_PASSWORD (e.g. in the IntelliJ run configuration).
@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private final UserService userService;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (adminPassword.isBlank()) return;
        if (!userService.getAllUsersByRole(Role.ADMIN).isEmpty()) return;

        User admin = new User();
        admin.setName("Administrator");
        admin.setAccountName("admin");
        admin.setPassword(adminPassword);
        admin.setRole(Role.ADMIN);
        userService.createUser(admin);
    }
}