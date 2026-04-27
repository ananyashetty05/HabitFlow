package com.habitflow.dto;

public record UserSummaryResponse(
    Long id,
    String name,
    String email,
    boolean emailVerified,
    boolean active,
    boolean adminVerified
) {}
