package com.dkostin.tictactoe.model;

/**
 * AI search strength levels.
 */
public enum Difficulty {
    EASY("Easy", "Casual — makes occasional tactical mistakes"),
    MEDIUM("Medium", "Medium — blocks threats with 2-ply lookahead"),
    HARD("Hard", "Hard — strong Alpha-Beta Minimax search"),
    UNBEATABLE("Unbeatable", "Unbeatable — optimal Minimax with Alpha-Beta & Zobrist TT");

    private final String displayName;
    private final String description;

    Difficulty(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }
}
