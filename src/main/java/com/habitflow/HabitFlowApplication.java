package com.habitflow;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.habitflow.entity.User;
import com.habitflow.repository.UserRepository;

@SpringBootApplication(exclude = {
    org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class
})
public class HabitFlowApplication {
    public static void main(String[] args) {
        SpringApplication.run(HabitFlowApplication.class, args);
    }

    @Bean
    @SuppressWarnings("unused")
    CommandLineRunner seedDevUser(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // Always ensure admin exists
            if (userRepository.findByEmail("admin@habitflow.local").isEmpty()) {
                User admin = new User();
                admin.setName("Admin");
                admin.setEmail("admin@habitflow.local");
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setEmailVerified(true);
                admin.setActive(true);
                admin.setAdminVerified(true);
                userRepository.save(admin);
            }
        };
    }
    // DatabaseExporterService auto-runs @PreDestroy on shutdown for TXT export
}
