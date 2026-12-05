package com.ecommerce.common.security;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Utilidades para consultar el usuario autenticado en el hilo actual.
 */
public final class CurrentUser {

    public static final String SYSTEM = "system";

    private CurrentUser() {
    }

    public static Optional<Authentication> authentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }
        return Optional.of(auth);
    }

    public static String username() {
        return authentication().map(Authentication::getName).orElse(SYSTEM);
    }

    public static boolean isAdmin() {
        return authentication()
                .map(a -> a.getAuthorities().stream().anyMatch(g -> "ROLE_ADMIN".equals(g.getAuthority())))
                .orElse(false);
    }

    /** Token JWT original (para propagarlo en llamadas entre servicios). */
    public static Optional<String> token() {
        return authentication()
                .filter(JwtAuthenticationToken.class::isInstance)
                .map(a -> ((JwtAuthenticationToken) a).getToken().getTokenValue());
    }
}
