package com.khalil.kilimosmart.features.auth.dto;

public record RegisterRequest(
        String username,
        String email,
        String password,
        String role,
        String phoneNumber,
        String preferredLanguage,
        String region
) {}
