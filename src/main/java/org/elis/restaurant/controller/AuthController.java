package org.elis.restaurant.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.elis.restaurant.dto.AuthResponse;
import org.elis.restaurant.dto.LoginRequest;
import org.elis.restaurant.dto.RegisterRequest;
import org.elis.restaurant.dto.UserResponse;
import org.elis.restaurant.facade.AuthFacade;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthFacade authFacade;

    /** Pubblico: crea un utente con ROLE_CUSTOMER. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authFacade.register(request);
    }

    /** Pubblico: restituisce il JWT da usare come "Authorization: Bearer ...". */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authFacade.login(request);
    }
}
