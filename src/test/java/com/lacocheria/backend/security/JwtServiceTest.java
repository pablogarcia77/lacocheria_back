package com.lacocheria.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void signedTokenExpiresExactlySixHoursAfterIssuance() {
        JwtService service = new JwtService(SECRET);
        String token = service.issueToken(new UserAccount("admin", "hash", UserRole.ADMINISTRADOR));
        var claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(token).getPayload();

        assertEquals("admin", claims.getSubject());
        assertEquals(Duration.ofHours(6), Duration.between(
                claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant()));
        assertEquals("admin", service.parseUsername(token));
    }

    @Test
    void rejectsOtherSignaturesAndExpiredTokens() {
        JwtService service = new JwtService(SECRET);
        String differentlySigned = new JwtService("fedcba9876543210fedcba9876543210")
                .issueToken(new UserAccount("admin", "hash", UserRole.ADMINISTRADOR));
        assertThrows(JwtException.class, () -> service.parseUsername(differentlySigned));

        String expired = Jwts.builder().subject("admin")
                .expiration(Date.from(Instant.now().minusSeconds(1)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
        assertThrows(ExpiredJwtException.class, () -> service.parseUsername(expired));
    }
}
