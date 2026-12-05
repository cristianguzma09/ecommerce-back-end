package com.ecommerce.common.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Rutas publicas adicionales de cada microservicio.
 *
 * @param publicPaths    rutas accesibles sin autenticacion (cualquier metodo)
 * @param publicGetPaths rutas accesibles sin autenticacion solo para GET
 */
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(List<String> publicPaths, List<String> publicGetPaths) {

    public SecurityProperties {
        publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
        publicGetPaths = publicGetPaths == null ? List.of() : List.copyOf(publicGetPaths);
    }
}
