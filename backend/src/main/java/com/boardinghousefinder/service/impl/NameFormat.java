package com.boardinghousefinder.service.impl;

/** "Maria Santos Cruz" -> "Maria C." (first name and last initial) for public places like reviews. */
final class NameFormat {

    private NameFormat() {
    }

    static String shortName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "Student";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        return parts[0] + " " + Character.toUpperCase(parts[parts.length - 1].charAt(0)) + ".";
    }
}
