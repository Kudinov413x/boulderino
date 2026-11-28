package boulderino.boulderino.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Service responsible for generating, parsing, and validating JSON Web Tokens (JWT).
 *
 * <p>Uses an HMAC-based signing key to generate signed tokens and verify
 * their authenticity. Tokens contain the user's email address as their subject
 * and are configured with a fixed expiration period.</p>
 */
@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expirationMillis = 1000L * 60 * 60; // 1 hour

    /**
     * Creates the JWT service using the configured secret key.
     *
     * @param secret the secret key injected from the application configuration
     */
    public JwtService(@Value("${jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Generates a signed JWT for the specified user.
     *
     * <p>The user's email address is stored as the token subject.
     * The token includes its issue time and expiration time.</p>
     *
     * @param email the email address of the user
     * @return the generated signed JWT
     */
    public String generateToken(String email) {
        return Jwts.builder()
            .subject(email)
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + expirationMillis))
            .signWith(secretKey)
            .compact();
    }

    /**
     * Extracts the email address from a JWT.
     *
     * @param token the JWT to parse
     * @return the email address stored as the token subject
     * @throws JwtException if the token is invalid, expired, or cannot be parsed
     * @throws IllegalArgumentException if the token is null or empty
     */
    public String extractEmail(String token) {
        return getClaims(token).getSubject();
    }

    /**
     * Checks whether a JWT is valid for the specified user.
     *
     * <p>Verifies the token signature, checks its expiration time,
     * and compares the subject with the expected email address.</p>
     *
     * @param token the JWT to validate
     * @param userEmail the email address expected in the token subject
     * @return {@code true} if the token is valid and belongs to the specified user;
     *         {@code false} otherwise
     */
    public boolean isTokenValid(String token, String userEmail) {
        try {
            Claims claims = getClaims(token);
            String email = claims.getSubject();
            boolean isExpired = claims.getExpiration().before(new Date());
            return email.equals(userEmail) && !isExpired;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Parses a JWT and retrieves its claims after verifying its signature.
     *
     * @param token the JWT to parse
     * @return the claims contained in the verified token
     * @throws JwtException if the token is invalid, expired, or cannot be parsed
     * @throws IllegalArgumentException if the token is null or empty
     */
    private Claims getClaims(String token) {
        return Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token).getPayload();
    }
}
