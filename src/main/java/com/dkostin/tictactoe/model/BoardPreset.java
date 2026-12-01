package com.dkostin.tictactoe.model;

import java.util.Optional;

/**
 * Curated board size and win-length presets.
 */
public enum BoardPreset {
    CLASSIC_3X3(new BoardRules(3, 3), "Classic 3x3", "3 in a row — classic duel"),
    TACTICAL_4X4(new BoardRules(4, 4), "Tactical 4x4", "4 in a row — expanded grid"),
    ARENA_5X5_4(new BoardRules(5, 4), "Arena 5x5 (4-to-Win)", "4 in a row — sharp open-board tactics"),
    CLASSIC_5X5_5(new BoardRules(5, 5), "Endurance 5x5 (5-to-Win)", "5 in a row — full line control"),
    GRAND_6X6_4(new BoardRules(6, 4), "Grand 6x6 (4-to-Win)", "4 in a row — wide tactical arena"),
    MASTER_7X7_5(new BoardRules(7, 5), "Master 7x7 (5-to-Win)", "5 in a row — Gomoku-style battle");

    private final BoardRules rules;
    private final String title;
    private final String description;

    BoardPreset(BoardRules rules, String title, String description) {
        this.rules = rules;
        this.title = title;
        this.description = description;
    }

    public BoardRules rules() {
        return rules;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public static Optional<BoardPreset> findMatching(BoardRules rules) {
        if (rules == null) {
            return Optional.empty();
        }
        for (BoardPreset preset : values()) {
            if (preset.rules.equals(rules)) {
                return Optional.of(preset);
            }
        }
        return Optional.empty();
    }

    @Override
    public String toString() {
        return title;
    }
}
