package com.khalil.kilimosmart.features.auth;

import org.springframework.stereotype.Component;

/**
 * Single Responsibility: normalizes Tanzanian local mobile numbers (07xx / 2557xx / +2557xx) to E.164 format.
 */
@Component
public class PhoneNumberNormalizer {

    public String normalizeTanzaniaPhone(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String digits = raw.replaceAll("[^0-9+]", "");
        if (digits.startsWith("0") && digits.length() == 10) {
            return "+255" + digits.substring(1);
        }
        if (digits.startsWith("255") && digits.length() == 12) {
            return "+" + digits;
        }
        if (digits.startsWith("+255") && digits.length() == 13) {
            return digits;
        }
        return digits.length() >= 9 ? digits : null;
    }
}
