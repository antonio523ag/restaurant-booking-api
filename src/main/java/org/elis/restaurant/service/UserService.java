package org.elis.restaurant.service;

import lombok.RequiredArgsConstructor;
import org.elis.restaurant.entity.Role;
import org.elis.restaurant.entity.User;
import org.elis.restaurant.exception.EmailAlreadyRegisteredException;
import org.elis.restaurant.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** Registrazione pubblica: il ruolo è sempre CUSTOMER, la password viene salvata in BCrypt. */
    public User registerCustomer(String fullName, String email, String rawPassword) {
        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException("L'email " + normalizedEmail + " è già registrata");
        }
        User user = User.builder()
                .fullName(fullName.trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(rawPassword))
                .role(Role.CUSTOMER)
                .enabled(true)
                .build();
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Utente con id " + id + " non trovato"));
    }
}
