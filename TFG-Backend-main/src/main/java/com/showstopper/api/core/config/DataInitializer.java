package com.showstopper.api.core.config;

import com.showstopper.api.domain.model.Role;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    /**
     * Crea el usuario administrador por defecto si no existe.
     *
     * @param args argumentos de línea de comandos
     */
    public void run(String... args) {
        if (userRepository.findByEmail("admin@showstopper.gg").isEmpty()) {
            userRepository.save(User.builder()
                    .username("admin")
                    .email("admin@showstopper.gg")
                    .password(passwordEncoder.encode("admin123"))
                    .passwordSetAt(LocalDateTime.now())
                    .role(Role.ADMIN)
                    .build());
            System.out.println(">>> DataInitializer: admin creado (admin@showstopper.gg / admin123)");
        }
    }
}
