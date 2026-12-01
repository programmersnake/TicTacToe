package com.dkostin.tictactoe.model;

/**
 * Explains why a requested move was rejected by the game engine.
 */
public enum MoveRejectionReason {
    NONE("Accepted"),
    GAME_ALREADY_OVER("The match has already finished"),
    OUT_OF_BOUNDS("Cell coordinates are outside the board"),
    CELL_OCCUPIED("That cell is already occupied");

    private final String message;

    MoveRejectionReason(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
