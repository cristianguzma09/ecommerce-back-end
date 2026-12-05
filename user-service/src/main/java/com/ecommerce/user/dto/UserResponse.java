package com.ecommerce.user.dto;

import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;
import java.time.LocalDateTime;

public record UserResponse(Long id, String username, String email, String fullName, Role role,
                           boolean active, LocalDateTime createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getFullName(),
                user.getRole(), user.isActive(), user.getCreatedAt());
    }
}
