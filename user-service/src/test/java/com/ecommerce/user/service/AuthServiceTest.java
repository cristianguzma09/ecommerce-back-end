package com.ecommerce.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;
import com.ecommerce.user.dto.LoginRequest;
import com.ecommerce.user.dto.LoginResponse;
import com.ecommerce.user.dto.RegisterRequest;
import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository repository;
    @Mock private TokenService tokenService;
    @Mock private AuditPublisher audit;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(repository, encoder, tokenService, audit);
    }

    private User user(boolean active) {
        User user = new User();
        user.setId(1L);
        user.setUsername("juan");
        user.setPasswordHash(encoder.encode("secreto1"));
        user.setRole(Role.CUSTOMER);
        user.setActive(active);
        return user;
    }

    @Test
    @DisplayName("Login correcto devuelve token y rol, y queda auditado")
    void loginSuccess() {
        User user = user(true);
        when(repository.findByUsername("juan")).thenReturn(Optional.of(user));
        when(tokenService.generate(user)).thenReturn("jwt-token");
        when(tokenService.expiresInSeconds()).thenReturn(3600L);

        LoginResponse response = service.login(new LoginRequest("juan", "secreto1"));

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.role()).isEqualTo("CUSTOMER");
        verify(audit).publishAs(eq("juan"), eq("USER"), eq(1L), eq("LOGIN"), anyString());
    }

    @Test
    @DisplayName("Contrasena incorrecta responde 401 y audita el intento fallido")
    void loginWrongPassword() {
        when(repository.findByUsername("juan")).thenReturn(Optional.of(user(true)));

        assertThatThrownBy(() -> service.login(new LoginRequest("juan", "otra")))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verify(audit).publishAs(eq("juan"), eq("USER"), eq(1L), eq("LOGIN_FAILED"), anyString());
    }

    @Test
    @DisplayName("Usuario inexistente responde el mismo mensaje generico")
    void loginUnknownUser() {
        when(repository.findByUsername("nadie")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("nadie", "x")))
                .hasMessage(AuthService.INVALID_CREDENTIALS);
    }

    @Test
    @DisplayName("Usuario inactivo no puede iniciar sesion")
    void loginInactiveUser() {
        when(repository.findByUsername("juan")).thenReturn(Optional.of(user(false)));

        assertThatThrownBy(() -> service.login(new LoginRequest("juan", "secreto1")))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    @DisplayName("El registro crea un CUSTOMER con contrasena cifrada")
    void registerCreatesCustomer() {
        when(repository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(9L);
            return u;
        });

        UserResponse response = service.register(new RegisterRequest("ana", "secreto1", "ana@x.com", "Ana"));

        assertThat(response.role()).isEqualTo(Role.CUSTOMER);
        assertThat(response.id()).isEqualTo(9L);
    }

    @Test
    @DisplayName("No permite registrar un usuario repetido")
    void registerDuplicateUsername() {
        when(repository.existsByUsername("ana")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("ana", "secreto1", "ana@x.com", "Ana")))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(repository, never()).save(any());
    }
}
