package org.elis.restaurant.security;

import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.elis.restaurant.config.JwtProperties;
import org.springframework.stereotype.Service;

/**
 * Generazione e validazione dei JWT firmati HMAC-SHA.
 * Claim: sub = email, uid = id utente, role = ruolo, iss = issuer configurato.
 */
@Slf4j
@Service
public class JwtService {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_USER_ID = "uid";

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
    }

    public String generateToken(AuthenticatedUser user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(user.getUsername())
                .issuer(properties.issuer())
                .claim(CLAIM_ROLE, user.role().name())
                .claim(CLAIM_USER_ID, user.id())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + properties.expirationMs()))
                .signWith(signingKey)
                .compact();
    }

    public long getExpirationMs() {
        return properties.expirationMs();
    }

    /** Restituisce l'email (subject) se il token è valido, altrimenti Optional.empty(). */
    public Optional<String> extractValidUsername(String token) {
        try {
            return Optional.ofNullable(parseClaims(token).getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("JWT non valido: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    public boolean isTokenValid(String token, AuthenticatedUser user) {
        return extractValidUsername(token)
                .map(username -> username.equalsIgnoreCase(user.getUsername()))
                .orElse(false);
    }

    private Claims parseClaims(String token) {
        // il parser verifica firma, scadenza (exp) e issuer
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(properties.issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
