package com.microloan.infrastructure.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.util.*;
import java.util.function.Function;

@Component @Slf4j
public class JwtUtil {
    @Value("${app.jwt.secret}") private String jwtSecret;
    @Value("${app.jwt.expiration-ms}") private long jwtExpirationMs;

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(
            Base64.getEncoder().encodeToString(jwtSecret.getBytes()));
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(UserDetails ud, UUID userId, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId.toString());
        claims.put("role", role);
        return Jwts.builder().claims(claims).subject(ud.getUsername())
            .issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
            .signWith(getSigningKey()).compact();
    }

    public String generateRefreshToken(UserDetails ud) {
        return Jwts.builder().subject(ud.getUsername())
            .issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + 604800000L))
            .signWith(getSigningKey()).compact();
    }

    public boolean isTokenValid(String token, UserDetails ud) {
        return extractUsername(token).equals(ud.getUsername()) && !isExpired(token);
    }

    public String extractUsername(String token) { return extractClaim(token, Claims::getSubject); }

    public UUID extractUserId(String token) {
        String id = extractAllClaims(token).get("userId", String.class);
        return id != null ? UUID.fromString(id) : null;
    }

    public String extractRole(String token) { return extractAllClaims(token).get("role", String.class); }

    private boolean isExpired(String token) { return extractClaim(token, Claims::getExpiration).before(new Date()); }

    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
    }
}
