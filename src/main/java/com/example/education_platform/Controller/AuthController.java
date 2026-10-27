package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.AuthResponse;
import com.example.education_platform.DTO.Dtos.CompleteRegistrationRequest;
import com.example.education_platform.DTO.Dtos.LoginRequest;
import com.example.education_platform.DTO.Dtos.MessageResponse;
import com.example.education_platform.DTO.Dtos.RegistrationInfo;
import com.example.education_platform.DTO.Dtos.RegistrationStartRequest;
import com.example.education_platform.DTO.Dtos.UserResponse;
import com.example.education_platform.Model.RegistrationToken;
import com.example.education_platform.Model.User;
import com.example.education_platform.ServiceImlpl.JwtImpl;
import com.example.education_platform.ServiceImlpl.RegistrationImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RegistrationImpl registrationImpl;
    private final AuthenticationManager authenticationManager;
    private final JwtImpl jwtImpl;

    // Step 1: sends the email. The answer is the same whether or not the address is already registered.
    @PostMapping("/register/start")
    public ResponseEntity<MessageResponse> startRegistration(@Valid @RequestBody RegistrationStartRequest req) {
        registrationImpl.start(req.name(), req.email(), req.role());
        return ResponseEntity.accepted()
                .body(new MessageResponse("If the address can be registered, an email with a link has been sent."));
    }

    // Used by the page opened from the email link (410 if the link is invalid or expired)
    @GetMapping("/register/info")
    public RegistrationInfo registrationInfo(@RequestParam String token) {
        RegistrationToken t = registrationImpl.verify(token);
        return new RegistrationInfo(t.getName(), t.getEmail(), t.getRole());
    }

    // Step 2: creates the account
    @PostMapping("/register/complete")
    public ResponseEntity<UserResponse> completeRegistration(@Valid @RequestBody CompleteRegistrationRequest req) {
        User saved = registrationImpl.complete(req.token(), req.accountName(), req.password());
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
