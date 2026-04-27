package com.habitflow.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.habitflow.dto.AuthResponse;
import com.habitflow.service.AuthService;
import com.habitflow.service.OtpService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class OtpController {

    private final OtpService otpService;
    private final AuthService authService;

    @PostMapping("/send-otp")
    public ResponseEntity<Map<String, String>> sendOtp(@RequestBody Map<String, String> body) {
        String name = body.get("name");
        String email = body.get("email");

        if (name == null || name.isBlank())
            return ResponseEntity.badRequest().body(Map.of("message", "Name is required"));
        if (email == null || email.isBlank())
            return ResponseEntity.badRequest().body(Map.of("message", "Email is required"));

        otpService.sendOtp(email, name);
        return ResponseEntity.ok(Map.of("message", "OTP sent to " + email));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyOtp(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String otp = body.get("otp");

        if (email == null || otp == null)
            return ResponseEntity.badRequest().body(Map.of("message", "Email and OTP are required"));

        String name = otpService.verifyOtp(email, otp);
        AuthService.RegisterResult result = authService.register(name, email);

        if (result.pending()) {
            return ResponseEntity.accepted().body(Map.of(
                "pending", true,
                "message", "Email verified! Your account is pending admin approval."
            ));
        }

        AuthResponse r = result.response();
        return ResponseEntity.ok(Map.of(
            "pending", false,
            "token", r.token(),
            "id", r.userId(),
            "name", r.name(),
            "email", r.email()
        ));
    }
}
