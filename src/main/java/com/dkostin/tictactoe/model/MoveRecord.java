package com.dkostin.tictactoe.model;

import java.util.Objects;

/**
 * Immutable entry describing a single move in a match timeline.
 */
public record MoveRecord(int moveNumber, Mark mark, String playerName, CellPos position) {

    public MoveRecord {
        if (moveNumber < 1) {
            throw new IllegalArgumentException("moveNumber must be >= 1, got " + moveNumber);
        }
        Objects.requireNonNull(mark, "mark");
        if (!mark.isOccupied()) {
            throw new IllegalArgumentException("Move mark must be X or O");
        }
        Objects.requireNonNull(position, "position");
        playerName = PlayerProfile.sanitizeName(playerName, "Player " + mark.symbol());
    }

    public String toCompactToken() {
        return mark.symbol() + ":" + position.toCoordinate();
    }

    public static MoveRecord fromCompactToken(
            int moveNumber, String token, String xName, String oName) {
        if (token == null || !token.contains(":")) {
            throw new IllegalArgumentException("Invalid move token: " + token);
        }
        String[] parts = token.split(":", 2);
        Mark mark = Mark.fromSymbol(parts[0].trim());
        CellPos pos = CellPos.parseCoordinate(parts[1].trim());
        String name = (mark == Mark.X) ? xName : oName;
        return new MoveRecord(moveNumber, mark, name, pos);
    }

    public String formatLogEntry() {
        return "#" + moveNumber + " " + playerName + " (" + mark.symbol() + ") -> " + position.toCoordinate();
    }
}
