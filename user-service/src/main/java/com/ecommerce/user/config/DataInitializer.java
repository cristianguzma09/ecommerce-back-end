package com.ecommerce.user.config;

import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;
import com.ecommerce.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea los usuarios semilla (administrador y cliente de prueba) si no existen.
 * Las contrasenas se toman de variables de entorno para no dejarlas fijas en el codigo.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String customerPassword;

    public DataInitializer(UserRepository repository, PasswordEncoder passwordEncoder,
                           @Value("${app.seed.admin-password:Admin123!}") String adminPassword,
                           @Value("${app.seed.customer-password:Cliente123!}") String customerPassword) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.customerPassword = customerPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed("admin", "admin@ecommerce.local", "Administrador", Role.ADMIN, adminPassword);
        seed("cliente", "cliente@ecommerce.local", "Cliente de Prueba", Role.CUSTOMER, customerPassword);
    }

    private void seed(String username, String email, String fullName, Role role, String password) {
        if (repository.existsByUsername(username)) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setRole(role);
        user.setActive(true);
        user.setPasswordHash(passwordEncoder.encode(password));
        repository.save(user);
        log.info("Usuario semilla creado: {} ({})", username, role);
    }
}
