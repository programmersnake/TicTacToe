package com.dkostin.tictactoe.model;

/**
 * Exception thrown when callers invoke strict move APIs with an illegal move.
 */
public class InvalidMoveException extends RuntimeException {

    private final MoveRejectionReason reason;

    public InvalidMoveException(MoveRejectionReason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public MoveRejectionReason getReason() {
        return reason;
    }
}
