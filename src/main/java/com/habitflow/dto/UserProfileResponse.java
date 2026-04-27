package com.habitflow.dto;

public record UserProfileResponse(
    Long id,
    String name,
    String email
) {
}
