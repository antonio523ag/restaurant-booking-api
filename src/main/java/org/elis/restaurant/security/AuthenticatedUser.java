package org.elis.restaurant.security;

import java.util.Collection;
import java.util.List;

import org.elis.restaurant.entity.Role;
import org.elis.restaurant.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Principal di Spring Security: tiene solo i dati necessari (niente entità JPA nel SecurityContext).
 * Si ottiene nei controller con {@code @AuthenticationPrincipal AuthenticatedUser user}.
 */
public record AuthenticatedUser(
        Long id,
        String email,
        String password,
        Role role,
        boolean enabled
) implements UserDetails {

    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getEmail(), user.getPassword(), user.getRole(),
                user.isEnabled());
    }

    public boolean hasRole(Role expected) {
        return role == expected;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.authority()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public String toString() {
        return "AuthenticatedUser[id=" + id + ", email=" + email + ", role=" + role + "]";
    }
}
