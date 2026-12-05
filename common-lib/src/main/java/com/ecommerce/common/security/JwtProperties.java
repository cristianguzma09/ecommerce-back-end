package com.ecommerce.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracion del token JWT compartida por todos los microservicios.
 *
 * @param secret            clave HMAC (minimo 32 caracteres)
 * @param issuer            emisor del token
 * @param expirationMinutes vigencia del token en minutos
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, String issuer, long expirationMinutes) {

    public JwtProperties {
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("app.jwt.secret debe tener al menos 32 caracteres");
        }
        if (issuer == null || issuer.isBlank()) {
            issuer = "ecommerce";
        }
        if (expirationMinutes <= 0) {
            expirationMinutes = 480;
        }
    }
}
