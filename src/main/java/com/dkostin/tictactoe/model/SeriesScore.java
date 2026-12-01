package com.dkostin.tictactoe.model;

/**
 * Immutable session scoreboard tracking X wins, O wins, draws, and active win streak.
 */
public record SeriesScore(int xWins, int oWins, int draws, int currentStreak, Mark streakHolder) {

    public static SeriesScore initial() {
        return new SeriesScore(0, 0, 0, 0, Mark.EMPTY);
    }

    public SeriesScore recordOutcome(GameStatus status) {
        return switch (status) {
            case X_WON -> new SeriesScore(
                xWins + 1,
                oWins,
                draws,
                streakHolder == Mark.X ? currentStreak + 1 : 1,
                Mark.X
            );
            case O_WON -> new SeriesScore(
                xWins,
                oWins + 1,
                draws,
                streakHolder == Mark.O ? currentStreak + 1 : 1,
                Mark.O
            );
            case DRAW -> new SeriesScore(xWins, oWins, draws + 1, 0, Mark.EMPTY);
            case IN_PROGRESS -> this;
        };
    }

    public SeriesScore swapped() {
        Mark swappedHolder = switch (streakHolder) {
            case X -> Mark.O;
            case O -> Mark.X;
            case EMPTY -> Mark.EMPTY;
        };
        return new SeriesScore(oWins, xWins, draws, currentStreak, swappedHolder);
    }

    public int totalMatches() {
        return xWins + oWins + draws;
    }
}
