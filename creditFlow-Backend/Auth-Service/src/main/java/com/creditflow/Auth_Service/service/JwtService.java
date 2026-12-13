package com.creditflow.Auth_Service.service;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {


@Value("${jwt.secret}")
private String jwtSecret;

@Value("${jwt.expiration}")
private long jwtExpiration;

// Generate JWT token
public String generateToken(String username, String role) {
    return generateToken(username, role, null);
}

public String generateToken(String username, String role, Long userId) {
    byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
    SecretKey secretKey = Keys.hmacShaKeyFor(keyBytes);

    long currentTime = System.currentTimeMillis();

    var builder = Jwts.builder()
            .subject(username)
            .claim("role", role);
    if (userId != null) {
        builder.claim("userId", userId);
    }
    return builder
            .issuedAt(new Date(currentTime))
            .expiration(new Date(currentTime + jwtExpiration))
            .signWith(secretKey)
            .compact();
}

// Extract username from JWT
public String extractUsername(String token) {
    return extractAllClaims(token).getSubject();
}

// Extract role from JWT
public String extractRole(String token) {
    return extractAllClaims(token).get("role", String.class);
}

// Validate JWT and extract claims
private Claims extractAllClaims(String token) {

    byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
    SecretKey secretKey = Keys.hmacShaKeyFor(keyBytes);

    return Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
}

// Check whether token belongs to the expected username
public boolean isTokenValid(String token, String username) {
    try {
        return username.equals(extractUsername(token));
    } catch (Exception exception) {
        return false;
    }
}
}
