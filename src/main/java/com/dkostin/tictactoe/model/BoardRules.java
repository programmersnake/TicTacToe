package com.dkostin.tictactoe.model;

/**
 * Validated board dimensions and win-length configuration.
 */
public record BoardRules(int size, int winLength) {

    public BoardRules {
        if (size < GameConfig.MIN_BOARD_SIZE || size > GameConfig.MAX_BOARD_SIZE) {
            throw new IllegalArgumentException(
                "Board size must be between " + GameConfig.MIN_BOARD_SIZE
                    + " and " + GameConfig.MAX_BOARD_SIZE + ", got " + size
            );
        }
        if (winLength < GameConfig.MIN_WIN_LENGTH || winLength > size) {
            throw new IllegalArgumentException(
                "Win length must be between " + GameConfig.MIN_WIN_LENGTH
                    + " and board size (" + size + "), got " + winLength
            );
        }
    }

    public static BoardRules classic() {
        return new BoardRules(3, 3);
    }

    public int totalCells() {
        return size * size;
    }

    public String displayLabel() {
        return size + "x" + size + " (" + winLength + "-to-Win)";
    }
}
