package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.InviteRequest;
import com.example.education_platform.DTO.Dtos.MessageResponse;
import com.example.education_platform.DTO.Dtos.RegisterRequest;
import com.example.education_platform.DTO.Dtos.UpdateUserRequest;
import com.example.education_platform.DTO.Dtos.UserResponse;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Service.UserService;
import com.example.education_platform.ServiceImlpl.RegistrationImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

// CORS is configured once in SecurityConfig, so no @CrossOrigin here.
// Adjust the roles in @PreAuthorize to whatever your app needs.
@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final RegistrationImpl registrationImpl;

    // ---- write operations (admin only) ----

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody RegisterRequest req) {
        if (req.role() == null) {
            throw new IllegalArgumentException("role is required");
        }
        User saved = userService.createUser(req.toUser(req.role()));
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(saved));
    }

    // An admin invites a teacher or another admin by email. The invited person chooses their own
    // account name and password through the link, so the admin never sees or sets a password.
    @PostMapping("/invite")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageResponse> inviteUser(@Valid @RequestBody InviteRequest req,
                                                      @AuthenticationPrincipal User admin) {
        registrationImpl.invite(req.name(), req.email(), req.role());
        log.info("Admin '{}' invited a new {}", admin.getAccountName(), req.role());
        return ResponseEntity.accepted().body(new MessageResponse("Invitation sent to " + req.email()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest req) {
        return UserResponse.from(userService.updateUser(id, req.toUser()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    // ---- read operations ----

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal User current) {
        return UserResponse.from(current);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> getAllUsers() {
        return toResponses(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(UserResponse::from)
                .orElseThrow(() -> new NoSuchElementException("User " + id + " not found"));
    }

    @GetMapping("/role/{role}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> getUsersByRole(@PathVariable Role role) {
        return toResponses(userService.getAllUsersByRole(role));
    }

    @GetMapping("/students")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<UserResponse> getStudents() {
        return toResponses(userService.getStudents());
    }

    @GetMapping("/teachers")
    public List<UserResponse> getTeachers() { // any authenticated user
        return toResponses(userService.getTeachers());
    }

    @GetMapping("/grade/{grade}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<UserResponse> getUsersByGrade(@PathVariable Grade grade) {
        return toResponses(userService.getUsersByGrade(grade));
    }

    @GetMapping("/subject/{subject}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<UserResponse> getUsersBySubject(@PathVariable Subject subject) {
        return toResponses(userService.getUsersBySubject(subject));
    }

    private static List<UserResponse> toResponses(List<User> users) {
        return users.stream().map(UserResponse::from).toList();
    }
}
