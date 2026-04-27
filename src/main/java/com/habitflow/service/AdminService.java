package com.habitflow.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.habitflow.dto.UserSummaryResponse;
import com.habitflow.entity.User;
import com.habitflow.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;

    @Value("${app.admin.email:admin@habitflow.local}")
    private String adminEmail;

    public void verifyAdmin(String email) {
        if (email == null || adminEmail == null || !adminEmail.equalsIgnoreCase(email.trim())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
    }

    public List<UserSummaryResponse> getAllUsers() {
        return userRepository.findAll().stream()
            .map(user -> new UserSummaryResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.isEmailVerified(),
                user.isActive(),
                user.isAdminVerified()
            ))
            .toList();
    }

    public List<UserSummaryResponse> getPendingUsers() {
        return userRepository.findAll().stream()
            .filter(user -> !user.isAdminVerified())
            .map(user -> new UserSummaryResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.isEmailVerified(),
                user.isActive(),
                false
            ))
            .toList();
    }

    public void approveUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.setAdminVerified(true);
        user.setActive(true);
        userRepository.save(user);
    }

    public void rejectUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.setAdminVerified(false);
        user.setActive(false);
        userRepository.save(user);
    }

    public void deleteUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        userRepository.deleteById(userId);
    }
}
