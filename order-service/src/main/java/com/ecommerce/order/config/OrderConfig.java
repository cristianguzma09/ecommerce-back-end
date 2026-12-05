package com.ecommerce.order.config;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OrderConfig {

    /**
     * Generador aleatorio para el pedido aleatorio (inyectable para pruebas deterministas).
     * Se usa SecureRandom (modulo java.base) porque las imagenes JRE minimas no incluyen jdk.random.
     */
    @Bean
    public RandomGenerator randomGenerator() {
        return new SecureRandom();
    }
}
