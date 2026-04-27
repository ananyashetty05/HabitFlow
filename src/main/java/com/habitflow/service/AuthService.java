package com.habitflow.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.habitflow.dto.AuthResponse;
import com.habitflow.dto.UserProfileResponse;
import com.habitflow.entity.User;
import com.habitflow.repository.UserRepository;
import com.habitflow.security.JwtTokenProvider;

@Service
public class AuthService {
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    public record RegisterResult(boolean pending, AuthResponse response) {}

    public RegisterResult register(String name, String email) {
        String normalizedEmail = normalizeEmail(email);
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required");
        }

        boolean isNewUser = userRepository.findByEmail(normalizedEmail).isEmpty();
        User user = userRepository.findByEmail(normalizedEmail).orElseGet(User::new);
        user.setName(name.trim());
        user.setEmail(normalizedEmail);
        user.setEmailVerified(true);
        user.setActive(true);
        if (isNewUser) {
            user.setAdminVerified(false);
        }
        userRepository.save(user);

        if (!user.isAdminVerified()) {
            return new RegisterResult(true, null);
        }

        return new RegisterResult(false, new AuthResponse(
            jwtTokenProvider.generateToken(user.getEmail()),
            user.getId(),
            user.getName(),
            user.getEmail()
        ));
    }

    public AuthResponse adminLogin(String email, String adminEmail) {
        String normalizedEmail = normalizeEmail(email);
        if (!normalizedEmail.equalsIgnoreCase(adminEmail == null ? "" : adminEmail.trim())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        User user = userRepository.findByEmail(normalizedEmail).orElseGet(User::new);
        user.setName("Admin");
        user.setEmail(normalizedEmail);
        user.setEmailVerified(true);
        user.setActive(true);
        user.setAdminVerified(true);
        userRepository.save(user);
        return new AuthResponse(
            jwtTokenProvider.generateToken(user.getEmail()),
            user.getId(),
            user.getName(),
            user.getEmail()
        );
    }

    public AuthResponse login(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account has been deactivated.");
        }

        return new AuthResponse(
            jwtTokenProvider.generateToken(user.getEmail()),
            user.getId(),
            user.getName(),
            user.getEmail()
        );
    }

    public UserProfileResponse getProfile(String email) {
        User user = findByEmail(email);
        return new UserProfileResponse(user.getId(), user.getName(), user.getEmail());
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(normalizeEmail(email))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        return email.trim().toLowerCase();
    }
}
