package com.khalil.kilimosmart.features.auth.dto;

import com.khalil.kilimosmart.features.auth.Role;

public record AuthResponse(
        String message,
        String token,
        String username,
        Role role,
        String preferredLanguage,
        String region,
        String phoneNumber
) {
    public static AuthResponse error(String message) {
        return new AuthResponse(message, null, null, null, null, null, null);
    }
}
