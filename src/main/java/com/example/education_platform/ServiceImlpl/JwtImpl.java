package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.function.Function;

@Service
public class JwtImpl {

    @Value("${jwt.secret}")      // Base64, at least 256 bits (from application-secret.properties)
    private String secretKey;

    @Value("${jwt.expiration}")  // milliseconds (was hardcoded to 30 hours before)
    private long expirationMs;

    private SecretKey key;

    @PostConstruct
    void init() {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey));
    }

    public String generateToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(user.getUsername())
                .claim("role", "ROLE_" + user.getRole().name())
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + expirationMs))
                .signWith(key)
                .compact();
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)   // throws JwtException if invalid, tampered or expired
                .getBody();
    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(extractAllClaims(token));
    }

    public String extractUserName(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractRole(String token) {
        return extractClaim(token, c -> c.get("role", String.class));
    }

    // True if the token was issued before the given moment (token times have a precision of one second)
    public boolean wasIssuedBefore(String token, Instant moment) {
        if (moment == null) return false;
        Date issuedAt = extractClaim(token, Claims::getIssuedAt);
        return issuedAt.toInstant().isBefore(moment.truncatedTo(ChronoUnit.SECONDS));
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        Date expiration = extractClaim(token, Claims::getExpiration);
        return extractUserName(token).equals(userDetails.getUsername())
                && expiration.after(new Date());
    }
}
