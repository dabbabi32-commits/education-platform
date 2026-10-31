package com.example.education_platform.ServiceImlpl;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

// A <video> element cannot send the "Authorization" header, so the player gets a short-lived link instead:
// .../stream?token=<signed token for this one video>. The token is signed with a key DERIVED from the JWT
// secret, so a playback token can never be used as a login token (and the other way round).
@Service
public class PlaybackTokenImpl {

    public record Token(String value, Instant expiresAt) {}

    @Value("${jwt.secret}")
    private String secret;

    // Must cover the whole video: the player keeps asking for chunks while it plays
    @Value("${app.video.playback-minutes:120}")
    private long minutes;

    private SecretKey key;

    @PostConstruct
    void init() throws NoSuchAlgorithmException {
        byte[] derived = MessageDigest.getInstance("SHA-256")
                .digest((secret + "|video-playback").getBytes(StandardCharsets.UTF_8));
        this.key = Keys.hmacShaKeyFor(derived);
    }

    public Token create(Long userId, Long videoId) {
        Instant expiresAt = Instant.now().plus(minutes, ChronoUnit.MINUTES);
        String value = Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("videoId", videoId)
                .setIssuedAt(new Date())
                .setExpiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
        return new Token(value, expiresAt);
    }

    public boolean isValidFor(String token, Long videoId) {
        try {
            Claims claims = Jwts.parserBuilder().setSigningKey(key).build()
                    .parseClaimsJws(token).getBody();
            Number tokenVideoId = claims.get("videoId", Number.class);
            return tokenVideoId != null && tokenVideoId.longValue() == videoId;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
