package com.dkostin.tictactoe.model;

import java.util.Objects;

/**
 * Result of attempting a move in a {@link com.dkostin.tictactoe.engine.GameSession}.
 */
public record MoveResult(
        boolean accepted,
        MoveRejectionReason rejectionReason,
        MoveRecord move,
        GameStatus status,
        WinningLine winningLine) {

    public MoveResult {
        Objects.requireNonNull(rejectionReason, "rejectionReason");
        Objects.requireNonNull(status, "status");
    }

    public static MoveResult accepted(MoveRecord move, GameStatus status, WinningLine winningLine) {
        return new MoveResult(true, MoveRejectionReason.NONE, move, status, winningLine);
    }

    public static MoveResult rejected(
            MoveRejectionReason reason, GameStatus currentStatus, WinningLine winningLine) {
        return new MoveResult(false, reason, null, currentStatus, winningLine);
    }
}
