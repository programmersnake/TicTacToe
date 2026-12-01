package com.dkostin.tictactoe.model;

/**
 * Immutable zero-based board coordinate with human-readable algebraic notation (e.g., A1, C2).
 */
public record CellPos(int row, int col) {

    public boolean isWithin(int boardSize) {
        return row >= 0 && row < boardSize && col >= 0 && col < boardSize;
    }

    /**
     * Formats position as row letter + 1-based column index (e.g., (0, 0) -> "A1", (2, 1) -> "C2").
     */
    public String toCoordinate() {
        char rowChar = (char) ('A' + row);
        return rowChar + Integer.toString(col + 1);
    }

    /**
     * Parses a coordinate token such as "A1" or "C2" back into a {@link CellPos}.
     */
    public static CellPos parseCoordinate(String token) {
        if (token == null || token.length() < 2) {
            throw new IllegalArgumentException("Invalid coordinate token: " + token);
        }
        String trimmed = token.trim().toUpperCase();
        char rowChar = trimmed.charAt(0);
        if (rowChar < 'A' || rowChar > 'Z') {
            throw new IllegalArgumentException("Invalid coordinate row: " + token);
        }
        int parsedRow = rowChar - 'A';
        int parsedCol;
        try {
            parsedCol = Integer.parseInt(trimmed.substring(1)) - 1;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid coordinate column: " + token, e);
        }
        if (parsedCol < 0) {
            throw new IllegalArgumentException("Column must be >= 1 in coordinate: " + token);
        }
        return new CellPos(parsedRow, parsedCol);
    }
}
