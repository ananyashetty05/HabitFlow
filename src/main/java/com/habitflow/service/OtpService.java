package com.habitflow.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OtpService {

    @Value("${brevo.api.key:}")
    private String brevoApiKey;

    @Value("${brevo.sender.email:noreply@habitflow.local}")
    private String senderEmail;

    @Value("${brevo.sender.name:HabitFlow}")
    private String senderName;

    private static final int OTP_EXPIRY_SECONDS = 300;

    private record OtpEntry(String otp, String name, Instant expiresAt) {}

    private final Map<String, OtpEntry> otpStore = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public void sendOtp(String email, String name) {
        String otp = String.valueOf(100000 + random.nextInt(900000));
        Instant expiresAt = Instant.now().plusSeconds(OTP_EXPIRY_SECONDS);
        otpStore.put(email.toLowerCase().trim(), new OtpEntry(otp, name, expiresAt));

        if (brevoApiKey == null || brevoApiKey.isBlank()) {
            System.out.println("==================================");
            System.out.println("  DEV MODE - OTP for " + email);
            System.out.println("  OTP: " + otp);
            System.out.println("==================================");
            return;
        }

        sendEmailViaBrevo(email, name, otp);
    }

    public String verifyOtp(String email, String otp) {
        String key = email.toLowerCase().trim();
        OtpEntry entry = otpStore.get(key);

        if (entry == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "No OTP found for this email. Please request a new one.");
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            otpStore.remove(key);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "OTP has expired. Please request a new one.");
        }
        if (!entry.otp().equals(otp.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Incorrect OTP. Please try again.");
        }

        otpStore.remove(key);
        return entry.name();
    }

    private void sendEmailViaBrevo(String toEmail, String toName, String otp) {
        String body = "{"
            + "\"sender\":{\"name\":\"" + senderName + "\",\"email\":\"" + senderEmail + "\"},"
            + "\"to\":[{\"email\":\"" + toEmail + "\",\"name\":\"" + toName + "\"}],"
            + "\"subject\":\"Your HabitFlow verification code\","
            + "\"htmlContent\":\"<div style='font-family:sans-serif;max-width:480px;margin:auto;padding:32px;"
            + "border-radius:12px;border:1px solid #e5e7eb'><h2>&#127807; HabitFlow</h2>"
            + "<p style='color:#6b7280'>Verify your email to create your account</p>"
            + "<div style='background:#f3f4f6;border-radius:10px;padding:24px;text-align:center;"
            + "letter-spacing:8px;font-size:32px;font-weight:700;color:#111827'>" + otp + "</div>"
            + "<p style='color:#9ca3af;font-size:13px;margin-top:20px'>Expires in 5 minutes.</p></div>\""
            + "}";

        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                .header("accept", "application/json")
                .header("api-key", brevoApiKey)
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 400) {
                System.err.println("Brevo error " + response.statusCode() + ": " + response.body());
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to send verification email. Please try again.");
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("Email send error: " + e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Failed to send verification email. Please try again.");
        }
    }
}
