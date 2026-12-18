package org.elis.restaurant.dto;

import org.elis.restaurant.entity.Role;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        Role role
) {
}
