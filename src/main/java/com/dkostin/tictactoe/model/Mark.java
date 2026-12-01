package com.dkostin.tictactoe.model;

/**
 * Represents the occupancy state of a board cell or a player's side.
 */
public enum Mark {
    EMPTY(""),
    X("X"),
    O("O");

    private final String symbol;

    Mark(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }

    public boolean isOccupied() {
        return this != EMPTY;
    }

    public Mark opposite() {
        return switch (this) {
            case X -> O;
            case O -> X;
            case EMPTY -> throw new IllegalStateException("EMPTY has no opposite mark");
        };
    }

    public static Mark fromSymbol(String symbol) {
        if ("X".equalsIgnoreCase(symbol)) {
            return X;
        }
        if ("O".equalsIgnoreCase(symbol)) {
            return O;
        }
        throw new IllegalArgumentException("Invalid mark symbol: " + symbol);
    }
}
