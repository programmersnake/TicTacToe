package com.dkostin.tictactoe.model;

import java.util.List;
import java.util.Objects;

/**
 * Immutable winning segment of {@code winLength} consecutive matching cells.
 */
public record WinningLine(Mark winner, List<CellPos> cells, WinDirection direction) {

    public WinningLine {
        Objects.requireNonNull(winner, "winner");
        Objects.requireNonNull(cells, "cells");
        Objects.requireNonNull(direction, "direction");
        if (!winner.isOccupied()) {
            throw new IllegalArgumentException("Winning mark must be X or O");
        }
        if (cells.isEmpty()) {
            throw new IllegalArgumentException("Winning cells cannot be empty");
        }
        cells = List.copyOf(cells);
    }

    public CellPos firstCell() {
        return cells.get(0);
    }

    public CellPos lastCell() {
        return cells.get(cells.size() - 1);
    }

    public boolean contains(int row, int col) {
        for (CellPos cell : cells) {
            if (cell.row() == row && cell.col() == col) {
                return true;
            }
        }
        return false;
    }
}
