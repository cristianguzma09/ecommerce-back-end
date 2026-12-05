package com.ecommerce.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway: unico punto de entrada para el frontend. Enruta /api/** hacia cada microservicio,
 * aplica CORS y publica la documentacion Swagger agregada de todos los servicios.
 * Las rutas /internal/** de los servicios no se exponen.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
