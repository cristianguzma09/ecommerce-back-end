package com.ecommerce.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;
import com.ecommerce.user.dto.CreateUserRequest;
import com.ecommerce.user.dto.UpdateUserRequest;
import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository repository;
    @Mock private AuditPublisher audit;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(repository, encoder, audit);
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static User existing(Long id, String username, Role role) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setEmail(username + "@x.com");
        user.setFullName(username);
        user.setRole(role);
        user.setActive(true);
        user.setPasswordHash("hash");
        return user;
    }

    @Test
    @DisplayName("El administrador crea usuarios con el rol indicado")
    void createsUserWithRole() {
        when(repository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = service.create(
                new CreateUserRequest("luis", "secreto1", "luis@x.com", "Luis", Role.ADMIN, null));

        assertThat(response.role()).isEqualTo(Role.ADMIN);
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("No permite correos duplicados")
    void rejectsDuplicatedEmail() {
        when(repository.existsByEmail("luis@x.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(
                new CreateUserRequest("luis", "secreto1", "luis@x.com", "Luis", Role.ADMIN, true)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Al actualizar sin contrasena se conserva la anterior")
    void updateKeepsPasswordWhenBlank() {
        User user = existing(2L, "juan", Role.CUSTOMER);
        when(repository.findById(2L)).thenReturn(Optional.of(user));
        when(repository.save(user)).thenReturn(user);

        service.update(2L, new UpdateUserRequest("juan", "", "nuevo@x.com", "Juan P", Role.CUSTOMER, false));

        assertThat(user.getPasswordHash()).isEqualTo("hash");
        assertThat(user.getEmail()).isEqualTo("nuevo@x.com");
        assertThat(user.isActive()).isFalse();
    }

    @Test
    @DisplayName("Un administrador no puede quitarse su propio rol")
    void adminCannotDemoteHimself() {
        when(repository.findById(1L)).thenReturn(Optional.of(existing(1L, "admin", Role.ADMIN)));

        assertThatThrownBy(() -> service.update(1L,
                new UpdateUserRequest("admin", null, "admin@x.com", "Admin", Role.CUSTOMER, true)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Un administrador no puede eliminarse a si mismo")
    void adminCannotDeleteHimself() {
        when(repository.findById(1L)).thenReturn(Optional.of(existing(1L, "admin", Role.ADMIN)));

        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(BusinessException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    @DisplayName("Eliminar un usuario inexistente responde 404")
    void deleteUnknownUser() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L)).hasMessageContaining("no encontrado");
    }
}
