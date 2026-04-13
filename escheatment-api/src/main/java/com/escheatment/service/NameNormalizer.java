package com.escheatment.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Normalizes names and addresses from raw state data into a consistent format.
 */
@Service
public class NameNormalizer {

    private static final Set<String> SUFFIXES = Set.of(
            "JR", "JR.", "SR", "SR.", "II", "III", "IV", "V",
            "MD", "M.D.", "PHD", "PH.D.", "ESQ", "ESQ.");

    private static final Pattern MULTI_SPACE = Pattern.compile("\\s{2,}");
    private static final Pattern NON_ALPHA = Pattern.compile("[^A-Za-z\\s.'-]");

    /**
     * Parse a raw full name string into parts: [firstName, middleName, lastName, suffix]
     */
    public String[] parseName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return new String[]{"", "", "", ""};
        }

        String cleaned = rawName.trim();
        cleaned = NON_ALPHA.matcher(cleaned).replaceAll(" ");
        cleaned = MULTI_SPACE.matcher(cleaned).replaceAll(" ");

        // Detect if format is "LAST, FIRST MIDDLE" (common in state data)
        String firstName = "", middleName = "", lastName = "", suffix = "";

        if (cleaned.contains(",")) {
            String[] parts = cleaned.split(",", 2);
            lastName = parts[0].trim();
            String rest = parts.length > 1 ? parts[1].trim() : "";
            String[] restParts = rest.split("\\s+");
            if (restParts.length >= 1) firstName = restParts[0];
            if (restParts.length >= 2) {
                // Check if last part is a suffix
                String lastPart = restParts[restParts.length - 1].toUpperCase();
                if (SUFFIXES.contains(lastPart)) {
                    suffix = lastPart;
                    if (restParts.length >= 3) {
                        middleName = restParts[1];
                    }
                } else if (restParts.length >= 3) {
                    middleName = restParts[1];
                } else {
                    middleName = restParts[1];
                }
            }
        } else {
            // Format: "FIRST MIDDLE LAST" or "FIRST LAST"
            String[] parts = cleaned.split("\\s+");

            // Check for suffix at end
            if (parts.length > 0) {
                String lastPart = parts[parts.length - 1].toUpperCase();
                if (SUFFIXES.contains(lastPart) && parts.length > 2) {
                    suffix = lastPart;
                    parts = java.util.Arrays.copyOf(parts, parts.length - 1);
                }
            }

            if (parts.length == 1) {
                lastName = parts[0];
            } else if (parts.length == 2) {
                firstName = parts[0];
                lastName = parts[1];
            } else if (parts.length >= 3) {
                firstName = parts[0];
                middleName = parts[1];
                lastName = parts[parts.length - 1];
                // If more than 3 parts, middle name gets everything between first and last
                if (parts.length > 3) {
                    StringBuilder mid = new StringBuilder();
                    for (int i = 1; i < parts.length - 1; i++) {
                        if (mid.length() > 0) mid.append(" ");
                        mid.append(parts[i]);
                    }
                    middleName = mid.toString();
                }
            }
        }

        return new String[]{
                toTitleCase(firstName),
                toTitleCase(middleName),
                toTitleCase(lastName),
                suffix.replace(".", "").toUpperCase()
        };
    }

    /**
     * Convert a string to Title Case.
     */
    public String toTitleCase(String input) {
        if (input == null || input.isBlank()) return "";
        String lower = input.toLowerCase().trim();
        if (lower.isEmpty()) return "";
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    /**
     * Normalize an address line — expand common abbreviations.
     */
    public String normalizeAddress(String address) {
        if (address == null || address.isBlank()) return "";
        String norm = address.trim().toUpperCase();
        norm = norm.replace(" ST ", " STREET ").replace(" ST.", " STREET");
        norm = norm.replace(" AVE ", " AVENUE ").replace(" AVE.", " AVENUE");
        norm = norm.replace(" BLVD ", " BOULEVARD ").replace(" BLVD.", " BOULEVARD");
        norm = norm.replace(" DR ", " DRIVE ").replace(" DR.", " DRIVE");
        norm = norm.replace(" LN ", " LANE ").replace(" LN.", " LANE");
        norm = norm.replace(" CT ", " COURT ").replace(" CT.", " COURT");
        norm = norm.replace(" RD ", " ROAD ").replace(" RD.", " ROAD");
        norm = norm.replace(" PL ", " PLACE ").replace(" PL.", " PLACE");
        norm = norm.replace(" APT ", " APARTMENT ").replace(" APT.", " APARTMENT");
        norm = norm.replace(" STE ", " SUITE ").replace(" STE.", " SUITE");
        return MULTI_SPACE.matcher(norm).replaceAll(" ").trim();
    }

    /**
     * Normalize a ZIP code to 5-digit format.
     */
    public String normalizeZip(String zip) {
        if (zip == null || zip.isBlank()) return "";
        String cleaned = zip.replaceAll("[^0-9]", "");
        if (cleaned.length() >= 5) return cleaned.substring(0, 5);
        return cleaned;
    }

    /**
     * Generate a dedup hash from normalized fields.
     */
    public String dedupHash(String firstName, String lastName, String address,
                            String propertyType, String sourceState) {
        String combined = String.join("|",
                nullSafe(lastName).toLowerCase(),
                nullSafe(firstName).toLowerCase(),
                nullSafe(address).toLowerCase(),
                nullSafe(propertyType).toLowerCase(),
                nullSafe(sourceState).toLowerCase()
        );
        return sha256(combined);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    private String nullSafe(String s) {
        return s == null ? "" : s.trim();
    }
}
