package com.creditflow.payment_service.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(
            "01234567890123456789012345678901".getBytes(StandardCharsets.US_ASCII));

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtSecret", SECRET);
    }

    @Test
    void extractsClaimsFromValidToken() throws Exception {
        String token = token(
                "{\"sub\":\"admin\",\"role\":\"ADMIN\",\"userId\":4,\"exp\":"
                        + (System.currentTimeMillis() / 1000 + 60) + "}");

        JwtService.AuthenticatedClaims claims = jwtService.extractClaims(token);

        assertEquals(4L, claims.userId());
        assertEquals("admin", claims.username());
        assertEquals("ADMIN", claims.role());
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        String token = token(
                "{\"sub\":\"admin\",\"role\":\"ADMIN\",\"userId\":4,\"exp\":"
                        + (System.currentTimeMillis() / 1000 - 60) + "}");

        assertThrows(IllegalArgumentException.class, () -> jwtService.extractClaims(token));
    }

    @Test
    void rejectsTokenThatIsNotYetValid() throws Exception {
        String token = token(
                "{\"sub\":\"admin\",\"role\":\"ADMIN\",\"userId\":4,\"exp\":"
                        + (System.currentTimeMillis() / 1000 + 60)
                        + ",\"nbf\":" + (System.currentTimeMillis() / 1000 + 60) + "}");

        assertThrows(IllegalArgumentException.class, () -> jwtService.extractClaims(token));
    }

    private String token(String claims) throws Exception {
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = encode(claims);
        String signingInput = header + "." + payload;

        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(Base64.getDecoder().decode(SECRET), "HmacSHA256"));
        String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.US_ASCII)));
        return signingInput + "." + signature;
    }

    private String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
