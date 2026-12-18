package org.elis.restaurant.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Proprietà JWT lette da application.yml (prefisso {@code app.jwt}).
 *
 * @param secret       chiave HMAC in Base64 (almeno 256 bit)
 * @param expirationMs durata del token in millisecondi
 * @param issuer       valore del claim "iss"
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank String secret,
        @Positive long expirationMs,
        @NotBlank String issuer
) {
}
