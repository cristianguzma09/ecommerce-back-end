package com.ecommerce.common.client;

import com.ecommerce.common.security.CurrentUser;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpRequestInterceptor;

/**
 * Propaga el token JWT del usuario en las llamadas REST entre microservicios.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClientCustomizer bearerTokenRelayCustomizer() {
        ClientHttpRequestInterceptor relay = (request, body, execution) -> {
            if (!request.getHeaders().containsHeader(HttpHeaders.AUTHORIZATION)) {
                CurrentUser.token().ifPresent(token -> request.getHeaders().setBearerAuth(token));
            }
            return execution.execute(request, body);
        };
        return builder -> builder.requestInterceptor(relay);
    }
}
