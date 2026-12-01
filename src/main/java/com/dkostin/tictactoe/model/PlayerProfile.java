package com.dkostin.tictactoe.model;

import java.util.Objects;

/**
 * Immutable descriptor of a participant in a match (human or AI).
 */
public record PlayerProfile(String name, Mark mark, boolean ai, Difficulty difficulty) {

    public PlayerProfile {
        Objects.requireNonNull(mark, "mark");
        if (!mark.isOccupied()) {
            throw new IllegalArgumentException("Player mark must be X or O");
        }
        name = sanitizeName(name, ai ? GameConfig.DEFAULT_AI_NAME : "Player " + mark.symbol());
        if (ai && difficulty == null) {
            difficulty = Difficulty.UNBEATABLE;
        }
    }

    public static PlayerProfile human(String rawName, Mark mark, String fallbackName) {
        String sanitized = sanitizeName(rawName, fallbackName);
        return new PlayerProfile(sanitized, mark, false, null);
    }

    public static PlayerProfile computer(String rawName, Mark mark, Difficulty difficulty) {
        Difficulty resolved = difficulty != null ? difficulty : Difficulty.UNBEATABLE;
        String fallback = GameConfig.DEFAULT_AI_NAME + " (" + resolved.displayName() + ")";
        String sanitized = sanitizeName(rawName, fallback);
        return new PlayerProfile(sanitized, mark, true, resolved);
    }

    public PlayerProfile withMark(Mark newMark) {
        return new PlayerProfile(name, newMark, ai, difficulty);
    }

    public static String sanitizeName(String rawName, String fallback) {
        String safeFallback = (fallback == null || fallback.isBlank()) ? "Player" : fallback.trim();
        if (rawName == null) {
            return truncate(safeFallback);
        }
        StringBuilder cleaned = new StringBuilder(rawName.length());
        for (int i = 0; i < rawName.length(); i++) {
            char c = rawName.charAt(i);
            cleaned.append(Character.isISOControl(c) ? ' ' : c);
        }
        String trimmed = cleaned.toString().trim().replaceAll("\\s+", " ");
        if (trimmed.isEmpty()) {
            return truncate(safeFallback);
        }
        return truncate(trimmed);
    }

    private static String truncate(String s) {
        if (s.length() <= GameConfig.MAX_PLAYER_NAME_LENGTH) {
            return s;
        }
        return s.substring(0, GameConfig.MAX_PLAYER_NAME_LENGTH).trim();
    }
}
