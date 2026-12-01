package com.dkostin.tictactoe.engine;

import com.dkostin.tictactoe.model.Board;
import com.dkostin.tictactoe.model.BoardRules;
import com.dkostin.tictactoe.model.GameStatus;
import com.dkostin.tictactoe.model.InvalidMoveException;
import com.dkostin.tictactoe.model.Mark;
import com.dkostin.tictactoe.model.MoveRejectionReason;
import com.dkostin.tictactoe.model.MoveResult;
import com.dkostin.tictactoe.model.PlayerProfile;
import com.dkostin.tictactoe.model.SeriesScore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameSessionAndInvalidMoveTest {

    @Test
    void rejectsOutOfBoundsMovesWithoutMutatingBoardOrTurn() {
        GameSession session = GameSession.humanVsHuman(BoardRules.classic(), "Alice", "Bob");

        int[][] badCoords = {{-1, 0}, {0, -1}, {3, 0}, {0, 3}, {10, 10}};
        for (int[] coord : badCoords) {
            MoveResult res = session.playMove(coord[0], coord[1]);
            assertFalse(res.accepted());
            assertEquals(MoveRejectionReason.OUT_OF_BOUNDS, res.rejectionReason());
            assertEquals(Mark.X, session.getCurrentTurn());
            assertEquals(0, session.getAppliedMoveCount());
        }

        InvalidMoveException ex = assertThrows(
            InvalidMoveException.class,
            () -> session.playMoveOrThrow(-1, 2)
        );
        assertEquals(MoveRejectionReason.OUT_OF_BOUNDS, ex.getReason());
    }

    @Test
    void rejectsOccupiedCellMovesForSelfAndOpponent() {
        GameSession session = GameSession.humanVsHuman(BoardRules.classic(), "Alice", "Bob");
        assertTrue(session.playMove(1, 1).accepted()); // X

        // Opponent O tries same cell
        MoveResult oppAttempt = session.playMove(1, 1);
        assertFalse(oppAttempt.accepted());
        assertEquals(MoveRejectionReason.CELL_OCCUPIED, oppAttempt.rejectionReason());
        assertEquals(Mark.O, session.getCurrentTurn());

        // O plays (0, 0), then X tries (1, 1) (own cell)
        assertTrue(session.playMove(0, 0).accepted());
        MoveResult selfAttempt = session.playMove(1, 1);
        assertFalse(selfAttempt.accepted());
        assertEquals(MoveRejectionReason.CELL_OCCUPIED, selfAttempt.rejectionReason());
        assertEquals(Mark.X, session.getCurrentTurn());
        assertEquals(2, session.getAppliedMoveCount());
    }

    @Test
    void rejectsMovesAfterWinOrDraw() {
        // Win scenario
        GameSession winSession = GameSession.humanVsHuman(BoardRules.classic(), "Alice", "Bob");
        winSession.playMove(0, 0); // X
        winSession.playMove(1, 0); // O
        winSession.playMove(0, 1); // X
        winSession.playMove(1, 1); // O
        MoveResult winningMove = winSession.playMove(0, 2); // X wins
        assertTrue(winningMove.accepted());
        assertEquals(GameStatus.X_WON, winningMove.status());

        MoveResult postWin = winSession.playMove(2, 2);
        assertFalse(postWin.accepted());
        assertEquals(MoveRejectionReason.GAME_ALREADY_OVER, postWin.rejectionReason());
        assertEquals(5, winSession.getAppliedMoveCount());

        // Draw scenario
        GameSession drawSession = GameSession.humanVsHuman(BoardRules.classic(), "Alice", "Bob");
        int[][] drawSequence = {
            {0, 0}, {0, 1}, {0, 2},
            {1, 1}, {1, 0}, {1, 2},
            {2, 1}, {2, 0}, {2, 2}
        };
        for (int[] mv : drawSequence) {
            assertTrue(drawSession.playMove(mv[0], mv[1]).accepted());
        }
        assertEquals(GameStatus.DRAW, drawSession.getStatus());

        MoveResult postDraw = drawSession.playMove(0, 0);
        assertFalse(postDraw.accepted());
        assertEquals(MoveRejectionReason.GAME_ALREADY_OVER, postDraw.rejectionReason());
    }

    @Test
    void humanVsHumanSharesSingleBoardAndTracksSeriesAndSideSwaps() {
        GameSession session = GameSession.humanVsHuman(BoardRules.classic(), "  Alice\t ", "");
        assertEquals("Alice", session.getPlayerX().name());
        assertEquals("Player 2", session.getPlayerO().name());

        session.playMove(0, 0); // X
        session.playMove(1, 1); // O
        Board snapshot = session.getBoardSnapshot();
        assertEquals(Mark.X, snapshot.getCell(0, 0));
        assertEquals(Mark.O, snapshot.getCell(1, 1));

        // Finish round with X winning
        session.playMove(0, 1); // X
        session.playMove(2, 1); // O
        session.playMove(0, 2); // X wins
        assertEquals(GameStatus.X_WON, session.getStatus());

        SeriesScore afterRound1 = session.getSeriesScore();
        assertEquals(1, afterRound1.xWins());
        assertEquals(0, afterRound1.oWins());
        assertEquals(1, afterRound1.currentStreak());
        assertEquals(Mark.X, afterRound1.streakHolder());

        // Swap sides: Alice becomes O, Player 2 becomes X
        session.startNewRound(true);
        assertEquals("Player 2", session.getPlayerX().name());
        assertEquals("Alice", session.getPlayerO().name());
        assertEquals(0, session.getAppliedMoveCount());
        assertEquals(GameStatus.IN_PROGRESS, session.getStatus());
        assertEquals(0, session.getSeriesScore().xWins());
        assertEquals(1, session.getSeriesScore().oWins());
        assertEquals(Mark.O, session.getSeriesScore().streakHolder());
    }

    @Test
    void sanitizesLongOrControlCharacterPlayerNames() {
        PlayerProfile profile = PlayerProfile.human("  VeryLongPlayerNameExceedingLimit  ", Mark.X, "Fallback");
        assertEquals(20, profile.name().length());
        assertFalse(profile.name().startsWith(" "));
    }
}
