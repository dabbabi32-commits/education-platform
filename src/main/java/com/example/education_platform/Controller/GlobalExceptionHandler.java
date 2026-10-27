package com.example.education_platform.Controller;

import com.example.education_platform.Service.DuplicateAccountException;
import com.example.education_platform.Service.InvalidRegistrationTokenException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

// Without this, every IllegalArgumentException/NoSuchElementException becomes a 500
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DuplicateAccountException.class)
    public ResponseEntity<Map<String, Object>> duplicate(DuplicateAccountException e) {
        return body(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(InvalidRegistrationTokenException.class)
    public ResponseEntity<Map<String, Object>> invalidToken(InvalidRegistrationTokenException e) {
        return body(HttpStatus.GONE, e.getMessage());
    }

    @ExceptionHandler(MailException.class)
    public ResponseEntity<Map<String, Object>> mailFailed(MailException e) {
        log.error("Could not send email", e); // the real cause (SMTP host, credentials...) goes to the server log only
        return body(HttpStatus.SERVICE_UNAVAILABLE, "The email could not be sent. Please try again later.");
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> notFound(NoSuchElementException e) {
        return body(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> badRequest(IllegalArgumentException e) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> badCredentials(AuthenticationException e) {
        return body(HttpStatus.UNAUTHORIZED, "Invalid account name or password");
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

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", status.value());
        map.put("message", message);
        return ResponseEntity.status(status).body(map);
    }
}
