package com.ecommerce.user.dto;

import com.ecommerce.user.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Actualizacion de usuario; la contrasena es opcional (si llega vacia no se cambia). */
public record UpdateUserRequest(
        @NotBlank @Size(min = 3, max = 50) String username,
        @Size(min = 6, max = 100) String password,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(max = 120) String fullName,
        @NotNull Role role,
        Boolean active) {
}
