package com.dkostin.tictactoe.model;

/**
 * Supported match modes.
 */
public enum GameMode {
    HUMAN_VS_AI("Human vs AI"),
    HUMAN_VS_HUMAN("Human vs Human");

    private final String displayName;

    GameMode(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public boolean isVsAi() {
        return this == HUMAN_VS_AI;
    }
}
