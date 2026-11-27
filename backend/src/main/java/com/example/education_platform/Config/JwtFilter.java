package com.example.education_platform.Config;

import com.example.education_platform.Model.User;
import com.example.education_platform.ServiceImlpl.CustomUserDetailsService;
import com.example.education_platform.ServiceImlpl.JwtImpl;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    // Request attribute read by SecurityErrorHandler, so the 401 can say WHY the token was refused
    public static final String AUTH_ERROR_ATTRIBUTE = "authError";

    public static final String TOKEN_EXPIRED = "TOKEN_EXPIRED";
    public static final String TOKEN_INVALID = "TOKEN_INVALID";
    public static final String PASSWORD_CHANGED = "PASSWORD_CHANGED";

    private final JwtImpl jwtImpl;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        try {
            String accountName = jwtImpl.extractUserName(token);
            if (accountName != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                // Authorities come from the database, so a deleted user or changed role takes effect immediately
                UserDetails userDetails = userDetailsService.loadUserByUsername(accountName);

                if (userDetails instanceof User user
                        && jwtImpl.wasIssuedBefore(token, user.getPasswordChangedAt())) {
                    // The password was changed after this session started: the old session ends
                    request.setAttribute(AUTH_ERROR_ATTRIBUTE, PASSWORD_CHANGED);
                } else if (jwtImpl.isTokenValid(token, userDetails)) {
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                } else {
                    request.setAttribute(AUTH_ERROR_ATTRIBUTE, TOKEN_INVALID);
                }
            }
        } catch (ExpiredJwtException e) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, TOKEN_INVALID);
        }

        filterChain.doFilter(request, response);
    }
}
