package com.example.education_platform.Config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

// Spring Security answers 401/403 in its filters, before GlobalExceptionHandler can see them,
// so they need their own handler to return a JSON body like the other errors.
// The "code" lets Angular react differently (for example "your session expired" vs a plain login).
@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    // 401: no token, expired token, invalid token, or token from before a password change
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        String code = (String) request.getAttribute(JwtFilter.AUTH_ERROR_ATTRIBUTE);
        if (code == null) {
            code = "NO_TOKEN";
        }
        String message = switch (code) {
            case JwtFilter.TOKEN_EXPIRED -> "Your session has expired. Please log in again.";
            case JwtFilter.PASSWORD_CHANGED -> "Your password was changed. Please log in again.";
            case JwtFilter.TOKEN_INVALID -> "Your session is not valid. Please log in again.";
            default -> "Authentication required. Please log in.";
        };
        write(response, 401, code, message);
    }

    // 403: logged in, but the role is not allowed to do this
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        write(response, 403, "ACCESS_DENIED",
                "Access denied: your role is not allowed to perform this action");
    }

    private void write(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":" + status
                + ",\"code\":\"" + code + "\""
                + ",\"message\":\"" + message + "\"}");
    }
}
