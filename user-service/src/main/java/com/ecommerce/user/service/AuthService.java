package com.ecommerce.user.service;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;
import com.ecommerce.user.dto.LoginRequest;
import com.ecommerce.user.dto.LoginResponse;
import com.ecommerce.user.dto.RegisterRequest;
import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login y auto-registro de clientes.
 */
@Service
public class AuthService {

    static final String INVALID_CREDENTIALS = "Usuario o contrasena incorrectos";

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuditPublisher audit;

    public AuthService(UserRepository repository, PasswordEncoder passwordEncoder,
                       TokenService tokenService, AuditPublisher audit) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = repository.findByUsername(request.username()).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            audit.publishAs(request.username(), "USER", user == null ? null : user.getId(), "LOGIN_FAILED",
                    "Credenciales invalidas");
            throw new BusinessException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }
        if (!user.isActive()) {
            audit.publishAs(user.getUsername(), "USER", user.getId(), "LOGIN_FAILED", "Usuario inactivo");
            throw new BusinessException(HttpStatus.FORBIDDEN, "El usuario esta inactivo");
        }
        audit.publishAs(user.getUsername(), "USER", user.getId(), "LOGIN", "Inicio de sesion exitoso");
        return new LoginResponse(tokenService.generate(user), user.getUsername(), user.getRole().name(),
                tokenService.expiresInSeconds());
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (repository.existsByUsername(request.username())) {
            throw BusinessException.conflict("El nombre de usuario ya existe");
        }
        if (repository.existsByEmail(request.email())) {
            throw BusinessException.conflict("El correo ya esta registrado");
        }
        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        user.setActive(true);
        User saved = repository.save(user);
        audit.publishAs(saved.getUsername(), "USER", saved.getId(), "REGISTER", "Registro de cliente");
        return UserResponse.from(saved);
    }
}
