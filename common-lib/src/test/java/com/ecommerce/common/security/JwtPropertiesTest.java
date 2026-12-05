package com.ecommerce.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

    @Test
    void rejectsShortSecrets() {
        assertThatThrownBy(() -> new JwtProperties("corta", "x", 10)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void appliesDefaults() {
        JwtProperties props = new JwtProperties("0123456789abcdef0123456789abcdef", null, 0);

        assertThat(props.issuer()).isEqualTo("ecommerce");
        assertThat(props.expirationMinutes()).isEqualTo(480);
    }
}
