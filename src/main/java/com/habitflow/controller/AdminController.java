package com.habitflow.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.habitflow.dto.UserSummaryResponse;
import com.habitflow.service.AdminService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    public ResponseEntity<List<UserSummaryResponse>> getAllUsers(Principal principal) {
        adminService.verifyAdmin(principal.getName());
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @GetMapping("/users/pending")
    public ResponseEntity<List<UserSummaryResponse>> getPendingUsers(Principal principal) {
        adminService.verifyAdmin(principal.getName());
        return ResponseEntity.ok(adminService.getPendingUsers());
    }

    @PostMapping("/users/{id}/approve")
    public ResponseEntity<Void> approveUser(@PathVariable Long id, Principal principal) {
        adminService.verifyAdmin(principal.getName());
        adminService.approveUser(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/users/{id}/reject")
    public ResponseEntity<Void> rejectUser(@PathVariable Long id, Principal principal) {
        adminService.verifyAdmin(principal.getName());
        adminService.rejectUser(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Principal principal) {
        adminService.verifyAdmin(principal.getName());
        adminService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
