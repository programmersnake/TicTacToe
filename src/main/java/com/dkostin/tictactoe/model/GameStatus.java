package com.dkostin.tictactoe.model;

import java.util.Optional;

/**
 * Current or terminal outcome state of a match.
 */
public enum GameStatus {
    IN_PROGRESS,
    X_WON,
    O_WON,
    DRAW;

    public boolean isTerminal() {
        return this != IN_PROGRESS;
    }

    public Optional<Mark> winnerMark() {
        return switch (this) {
            case X_WON -> Optional.of(Mark.X);
            case O_WON -> Optional.of(Mark.O);
            case IN_PROGRESS, DRAW -> Optional.empty();
        };
    }

    public static GameStatus fromWinner(Mark mark) {
        return switch (mark) {
            case X -> X_WON;
            case O -> O_WON;
            case EMPTY -> throw new IllegalArgumentException("EMPTY cannot be a winner");
        };
    }
}
