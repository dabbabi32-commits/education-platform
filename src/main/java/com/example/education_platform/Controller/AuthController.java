package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.AuthResponse;
import com.example.education_platform.DTO.Dtos.LoginRequest;
import com.example.education_platform.DTO.Dtos.RegisterRequest;
import com.example.education_platform.DTO.Dtos.UserResponse;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.User;
import com.example.education_platform.Service.UserService;
import com.example.education_platform.ServiceImlpl.JwtImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtImpl jwtImpl;

    // Public self-registration: only STUDENT or PARENT. Teachers/admins are created by an admin.
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest req) {
        Role role = req.role() == null ? Role.STUDENT : req.role();
        if (role != Role.STUDENT && role != Role.PARENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only STUDENT or PARENT accounts can self-register");
        }
        User saved = userService.createUser(req.toUser(role));
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(saved));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        // Throws AuthenticationException on bad credentials (mapped to 401 in GlobalExceptionHandler)
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.accountName(), req.password()));
        User user = (User) auth.getPrincipal();
        return new AuthResponse(jwtImpl.generateToken(user), UserResponse.from(user));
    }
}