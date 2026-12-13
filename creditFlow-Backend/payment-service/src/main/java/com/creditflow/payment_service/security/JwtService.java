package com.creditflow.payment_service.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String jwtSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public record AuthenticatedClaims(Long userId, String username, String role) {}

    public AuthenticatedClaims extractClaims(String token)
            throws IOException, GeneralSecurityException {

        String[] parts = token.split("\\.");

        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid JWT");
        }

        // Check JWT algorithm
        String headerJson = new String(
                Base64.getUrlDecoder().decode(parts[0]),
                StandardCharsets.UTF_8
        );

        JsonNode header = objectMapper.readTree(headerJson);

        if (!"HS256".equals(header.get("alg").asText())) {
            throw new IllegalArgumentException("Invalid JWT algorithm");
        }

        // Verify JWT signature
        String secret = jwtSecret.trim();

        if (secret.startsWith("\"") && secret.endsWith("\"")) {
            secret = secret.substring(1, secret.length() - 1);
        }

        byte[] secretBytes = Base64.getDecoder().decode(secret);

        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));

        byte[] expectedSignature = mac.doFinal(
                (parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8)
        );

        byte[] actualSignature = Base64.getUrlDecoder().decode(parts[2]);

        if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
            throw new IllegalArgumentException("Invalid JWT signature");
        }

        // Read JWT claims
        String payloadJson = new String(
                Base64.getUrlDecoder().decode(parts[1]),
                StandardCharsets.UTF_8
        );

        JsonNode claims = objectMapper.readTree(payloadJson);

        // Check expiration
        if (claims.has("exp")
                && claims.get("exp").asLong() <= System.currentTimeMillis() / 1000) {
            throw new IllegalArgumentException("JWT expired");
        }

        // Check not-before time
        if (claims.has("nbf")
                && claims.get("nbf").asLong() > System.currentTimeMillis() / 1000) {
            throw new IllegalArgumentException("JWT not active");
        }

        return new AuthenticatedClaims(
                claims.get("userId").asLong(),
                claims.get("sub").asText(),
                claims.get("role").asText()
        );
    }
}