package com.dkostin.tictactoe.model;

/**
 * Orientation of a winning line on the board.
 */
public enum WinDirection {
    HORIZONTAL(0, 1),
    VERTICAL(1, 0),
    MAIN_DIAGONAL(1, 1),
    ANTI_DIAGONAL(1, -1);

    private final int dRow;
    private final int dCol;

    WinDirection(int dRow, int dCol) {
        this.dRow = dRow;
        this.dCol = dCol;
    }

    public int dRow() {
        return dRow;
    }

    public int dCol() {
        return dCol;
    }
}
