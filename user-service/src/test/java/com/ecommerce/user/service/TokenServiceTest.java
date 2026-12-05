package com.ecommerce.user.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.common.security.JwtConfig;
import com.ecommerce.common.security.JwtProperties;
import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;
import java.time.Clock;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class TokenServiceTest {

    @Test
    @DisplayName("El token emitido es valido para los demas servicios e incluye usuario y rol")
    void generatedTokenIsDecodable() {
        JwtProperties properties = new JwtProperties("test-secret-0123456789-0123456789-abcdef", "ecommerce", 60);
        JwtConfig config = new JwtConfig();
        SecretKey key = config.jwtSecretKey(properties);
        TokenService tokenService = new TokenService(config.jwtEncoder(key), properties, Clock.systemUTC());
        JwtDecoder decoder = config.jwtDecoder(key, properties);
        User user = new User();
        user.setId(5L);
        user.setUsername("juan");
        user.setRole(Role.ADMIN);

        Jwt jwt = decoder.decode(tokenService.generate(user));

        assertThat(jwt.getSubject()).isEqualTo("juan");
        assertThat(jwt.getClaimAsString(JwtConfig.ROLE_CLAIM)).isEqualTo("ADMIN");
        assertThat(tokenService.expiresInSeconds()).isEqualTo(3600);
    }
}
