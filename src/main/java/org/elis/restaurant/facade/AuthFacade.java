package org.elis.restaurant.facade;

import lombok.RequiredArgsConstructor;
import org.elis.restaurant.dto.AuthResponse;
import org.elis.restaurant.dto.LoginRequest;
import org.elis.restaurant.dto.RegisterRequest;
import org.elis.restaurant.dto.UserResponse;
import org.elis.restaurant.entity.User;
import org.elis.restaurant.mapper.UserMapper;
import org.elis.restaurant.security.AuthenticatedUser;
import org.elis.restaurant.security.JwtService;
import org.elis.restaurant.service.UserService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthFacade {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public UserResponse register(RegisterRequest request) {
        User user = userService.registerCustomer(request.fullName(), request.email(), request.password());
        return userMapper.toResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password()));

        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);
        UserResponse user = userMapper.toResponse(userService.getById(principal.id()));

        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), user);
    }
}
