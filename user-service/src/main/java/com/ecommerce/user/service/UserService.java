package com.ecommerce.user.service;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.security.CurrentUser;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.user.domain.User;
import com.ecommerce.user.dto.CreateUserRequest;
import com.ecommerce.user.dto.UpdateUserRequest;
import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.repository.UserRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestion de usuarios (solo administradores).
 */
@Service
public class UserService {

    private static final String ENTITY = "USER";

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AuditPublisher audit;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder, AuditPublisher audit) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(get(id));
    }

    @Transactional(readOnly = true)
    public UserResponse findByUsername(String username) {
        return repository.findByUsername(username).map(UserResponse::from)
                .orElseThrow(() -> BusinessException.notFound("Usuario no encontrado: " + username));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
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
        user.setRole(request.role());
        user.setActive(request.active() == null || request.active());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        User saved = repository.save(user);
        audit.publish(ENTITY, saved.getId(), "CREATE", "Usuario " + saved.getUsername() + " con rol " + saved.getRole());
        return UserResponse.from(saved);
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = get(id);
        if (repository.existsByUsernameAndIdNot(request.username(), id)) {
            throw BusinessException.conflict("El nombre de usuario ya existe");
        }
        if (repository.existsByEmailAndIdNot(request.email(), id)) {
            throw BusinessException.conflict("El correo ya esta registrado");
        }
        boolean self = user.getUsername().equals(CurrentUser.username());
        if (self && (request.role() != user.getRole() || Boolean.FALSE.equals(request.active()))) {
            throw BusinessException.badRequest("No puede cambiar su propio rol ni desactivarse");
        }
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setRole(request.role());
        if (request.active() != null) {
            user.setActive(request.active());
        }
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        User saved = repository.save(user);
        audit.publish(ENTITY, id, "UPDATE", "Usuario " + saved.getUsername() + " actualizado");
        return UserResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        User user = get(id);
        if (user.getUsername().equals(CurrentUser.username())) {
            throw BusinessException.badRequest("No puede eliminar su propio usuario");
        }
        repository.delete(user);
        audit.publish(ENTITY, id, "DELETE", "Usuario " + user.getUsername() + " eliminado");
    }

    private User get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Usuario no encontrado: " + id));
    }
}
