package org.example.infrastructure;

import org.example.application.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    ApplicationRunner bootstrapAdmin(AuthService auth,
        @Value("${BOOTSTRAP_ADMIN_USERNAME:admin}") String username,
        @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String password) {
        return args -> {
            if (!password.isBlank()) {
                auth.bootstrapAdmin(username, password);
            }
        };
    }
}
