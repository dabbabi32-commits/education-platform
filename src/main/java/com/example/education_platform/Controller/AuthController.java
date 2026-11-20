package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.AuthResponse;
import com.example.education_platform.DTO.Dtos.CompleteRegistrationRequest;
import com.example.education_platform.DTO.Dtos.ForgotPasswordRequest;
import com.example.education_platform.DTO.Dtos.LoginRequest;
import com.example.education_platform.DTO.Dtos.MessageResponse;
import com.example.education_platform.DTO.Dtos.PasswordHintRequest;
import com.example.education_platform.DTO.Dtos.PasswordHintResponse;
import com.example.education_platform.DTO.Dtos.RegistrationInfo;
import com.example.education_platform.DTO.Dtos.RegistrationStartRequest;
import com.example.education_platform.DTO.Dtos.ResetInfoResponse;
import com.example.education_platform.DTO.Dtos.ResetPasswordRequest;
import com.example.education_platform.DTO.Dtos.UserResponse;
import com.example.education_platform.Model.RegistrationToken;
import com.example.education_platform.Model.User;
import com.example.education_platform.Service.PasswordChangedRecentlyException;
import com.example.education_platform.Service.UserService;
import com.example.education_platform.ServiceImlpl.JwtImpl;
import com.example.education_platform.ServiceImlpl.PasswordResetImpl;
import com.example.education_platform.ServiceImlpl.RegistrationImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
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
    private final PasswordResetImpl passwordResetImpl;
    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtImpl jwtImpl;

    // ---- sign-up and invitations ----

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
        User saved = registrationImpl.complete(req.token(), req.accountName(), req.password(), req.phoneNumber(), req.grade());
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(saved));
    }

    // ---- login ----

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.accountName(), req.password()));
        } catch (BadCredentialsException e) {
            // Wrong password. If it is the one that was replaced in the last days, say so.
            if (userService.isRecentlyReplacedPassword(req.accountName(), req.password())) {
                throw new PasswordChangedRecentlyException();
            }
            throw e; // mapped to 401 "Invalid account name or password" in GlobalExceptionHandler
        }
        User user = (User) auth.getPrincipal();
        return new AuthResponse(jwtImpl.generateToken(user), UserResponse.from(user));
    }

    // ---- forgot password ----

    // Step 1: account name -> masked email (POST so the account name is not written in URLs and logs)
    @PostMapping("/password/hint")
    public PasswordHintResponse passwordHint(@Valid @RequestBody PasswordHintRequest req) {
        return new PasswordHintResponse(passwordResetImpl.emailHint(req.accountName()));
    }

    // Step 2: account name + full email -> email with the reset link (same answer whether it matched or not)
    @PostMapping("/password/forgot")
    public ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        passwordResetImpl.requestReset(req.accountName(), req.email());
        return ResponseEntity.accepted()
                .body(new MessageResponse("If the details match an account, an email with a reset link has been sent."));
    }

    // Used by the page opened from the email link (410 if the link is invalid or expired)
    @GetMapping("/password/reset-info")
    public ResetInfoResponse resetInfo(@RequestParam String token) {
        return new ResetInfoResponse(passwordResetImpl.verify(token).getAccountName());
    }

    // Step 3: sets the new password (400 if it equals the old one)
    @PostMapping("/password/reset")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        passwordResetImpl.reset(req.token(), req.newPassword());
        return new MessageResponse("Password changed.");
    }
}
