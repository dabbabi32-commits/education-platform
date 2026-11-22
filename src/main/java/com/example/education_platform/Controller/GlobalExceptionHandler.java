package com.example.education_platform.Controller;

import com.example.education_platform.Service.ConflictException;
import com.example.education_platform.Service.DuplicateAccountException;
import com.example.education_platform.Service.InvalidRegistrationTokenException;
import com.example.education_platform.Service.InvalidPairingCodeException;
import com.example.education_platform.Service.InvalidResetTokenException;
import com.example.education_platform.Service.PasswordChangedRecentlyException;
import com.example.education_platform.Service.TooManyAttemptsException;
import com.example.education_platform.Service.VideoAccessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

// Without this, every IllegalArgumentException/NoSuchElementException becomes a 500
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DuplicateAccountException.class)
    public ResponseEntity<Map<String, Object>> duplicate(DuplicateAccountException e) {
        return body(HttpStatus.CONFLICT, e.getMessage(), null);
    }

    @ExceptionHandler(InvalidRegistrationTokenException.class)
    public ResponseEntity<Map<String, Object>> invalidToken(InvalidRegistrationTokenException e) {
        return body(HttpStatus.GONE, e.getMessage(), null);
    }

    @ExceptionHandler(InvalidResetTokenException.class)
    public ResponseEntity<Map<String, Object>> invalidResetToken(InvalidResetTokenException e) {
        return body(HttpStatus.GONE, e.getMessage(), null);
    }

    @ExceptionHandler(PasswordChangedRecentlyException.class)
    public ResponseEntity<Map<String, Object>> passwordChangedRecently(PasswordChangedRecentlyException e) {
        return body(HttpStatus.UNAUTHORIZED, e.getMessage(), "PASSWORD_CHANGED_RECENTLY");
    }

    @ExceptionHandler(VideoAccessException.class)
    public ResponseEntity<Map<String, Object>> videoAccess(VideoAccessException e) {
        return body(HttpStatus.FORBIDDEN, e.getMessage(), e.getCode());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> tooLarge(MaxUploadSizeExceededException e) {
        return body(HttpStatus.valueOf(413), "The file is too large. Check the upload limit.", "FILE_TOO_LARGE");
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> stale(ConflictException e) {
        return body(HttpStatus.CONFLICT, e.getMessage(), "STALE_DATA");
    }

    @ExceptionHandler(InvalidPairingCodeException.class)
    public ResponseEntity<Map<String, Object>> invalidPairingCode(InvalidPairingCodeException e) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage(), "INVALID_PAIRING_CODE");
    }

    @ExceptionHandler(TooManyAttemptsException.class)
    public ResponseEntity<Map<String, Object>> tooManyAttempts(TooManyAttemptsException e) {
        return body(HttpStatus.TOO_MANY_REQUESTS, e.getMessage(), "TOO_MANY_ATTEMPTS");
    }

    // For example two people linking the same student at the same moment
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> conflict(DataIntegrityViolationException e) {
        log.warn("Data integrity violation", e);
        return body(HttpStatus.CONFLICT, "This change conflicts with existing data. Please reload and try again.", null);
    }

    @ExceptionHandler(MailException.class)
    public ResponseEntity<Map<String, Object>> mailFailed(MailException e) {
        log.error("Could not send email", e); // the real cause (SMTP host, credentials...) goes to the server log only
        return body(HttpStatus.SERVICE_UNAVAILABLE, "The email could not be sent. Please try again later.", null);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> notFound(NoSuchElementException e) {
        return body(HttpStatus.NOT_FOUND, e.getMessage(), null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> badRequest(IllegalArgumentException e) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage(), null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> badCredentials(AuthenticationException e) {
        return body(HttpStatus.UNAUTHORIZED, "Invalid account name or password", "BAD_CREDENTIALS");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> fields.put(f.getField(), f.getDefaultMessage()));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", 400);
        map.put("message", "Validation failed");
        map.put("fields", fields);
        return ResponseEntity.badRequest().body(map);
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message, String code) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", status.value());
        if (code != null) {
            map.put("code", code);
        }
        map.put("message", message);
        return ResponseEntity.status(status).body(map);
    }
}
