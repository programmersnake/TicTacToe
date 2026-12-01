package com.dkostin.tictactoe.engine;

import com.dkostin.tictactoe.model.BoardRules;
import com.dkostin.tictactoe.model.Difficulty;
import com.dkostin.tictactoe.model.GameMode;
import com.dkostin.tictactoe.model.GameStatus;
import com.dkostin.tictactoe.model.Mark;
import com.dkostin.tictactoe.model.PlayerProfile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UndoRedoTest {

    @Test
    void pvpUndoRedoRestoresBoardTerminalStatusSeriesScoreAndTruncatesBranch() {
        GameSession session = GameSession.humanVsHuman(BoardRules.classic(), "Alex", "Sam");
        assertFalse(session.canUndo());
        assertFalse(session.canRedo());

        session.playMove(0, 0); // X
        session.playMove(1, 0); // O
        session.playMove(0, 1); // X
        session.playMove(1, 1); // O
        session.playMove(0, 2); // X wins

        assertEquals(GameStatus.X_WON, session.getStatus());
        assertEquals(1, session.getSeriesScore().xWins());

        // Undo winning move -> returns to IN_PROGRESS and rolls back SeriesScore!
        assertTrue(session.undo());
        assertEquals(GameStatus.IN_PROGRESS, session.getStatus());
        assertTrue(session.getWinningLine().isEmpty());
        assertEquals(0, session.getSeriesScore().xWins());
        assertEquals(Mark.X, session.getCurrentTurn());
        assertEquals(4, session.getAppliedMoveCount());
        assertTrue(session.canRedo());

        // Redo winning move -> restores X_WON and SeriesScore!
        assertTrue(session.redo());
        assertEquals(GameStatus.X_WON, session.getStatus());
        assertEquals(1, session.getSeriesScore().xWins());
        assertFalse(session.canRedo());

        // Undo twice, then play an alternative move -> truncates redo branch
        assertTrue(session.undo());
        assertTrue(session.undo());
        assertEquals(3, session.getAppliedMoveCount());
        assertEquals(Mark.O, session.getCurrentTurn());

        assertTrue(session.playMove(2, 2).accepted());
        assertFalse(session.canRedo());
        assertEquals(4, session.getAppliedMoveCount());
    }

    @Test
    void vsAiUndoRedoHandlesFullHumanPlusAiTurnPairsAndOpeningAiMove() {
        // Case 1: Human is X, AI is O
        GameSession humanFirst = new GameSession(
            BoardRules.classic(),
            GameMode.HUMAN_VS_AI,
            PlayerProfile.human("Human", Mark.X, "Human"),
            PlayerProfile.computer("AI", Mark.O, Difficulty.UNBEATABLE)
        );
        humanFirst.playMove(1, 1); // Human X
        humanFirst.playMove(0, 0); // AI O
        assertEquals(2, humanFirst.getAppliedMoveCount());
        assertTrue(humanFirst.canUndo());

        assertTrue(humanFirst.undo());
        assertEquals(0, humanFirst.getAppliedMoveCount());
        assertEquals(Mark.X, humanFirst.getCurrentTurn());
        assertTrue(humanFirst.canRedo());

        assertTrue(humanFirst.redo());
        assertEquals(2, humanFirst.getAppliedMoveCount());
        assertEquals(Mark.X, humanFirst.getCurrentTurn());

        // Case 2: AI is X (goes first), Human is O
        GameSession aiFirst = new GameSession(
            BoardRules.classic(),
            GameMode.HUMAN_VS_AI,
            PlayerProfile.computer("AI", Mark.X, Difficulty.UNBEATABLE),
            PlayerProfile.human("Human", Mark.O, "Human")
        );
        aiFirst.playMove(1, 1); // AI opening X
        assertFalse(aiFirst.canUndo(), "Cannot undo AI opening move before Human has played");

        aiFirst.playMove(0, 0); // Human O
        aiFirst.playMove(0, 2); // AI X
        assertEquals(3, aiFirst.getAppliedMoveCount());
        assertTrue(aiFirst.canUndo());

        // Undo rewinds Human O + AI X, leaving AI's opening X intact!
        assertTrue(aiFirst.undo());
        assertEquals(1, aiFirst.getAppliedMoveCount());
        assertEquals(Mark.O, aiFirst.getCurrentTurn());
        assertEquals(Mark.X, aiFirst.getBoardSnapshot().getCell(1, 1));
    }

    @Test
    void vsAiUndoAfterHumanImmediateWinUndoesSinglePly() {
        GameSession session = new GameSession(
            BoardRules.classic(),
            GameMode.HUMAN_VS_AI,
            PlayerProfile.human("Human", Mark.X, "Human"),
            PlayerProfile.computer("AI", Mark.O, Difficulty.EASY)
        );
        session.playMove(0, 0); // H
        session.playMove(1, 0); // AI
        session.playMove(0, 1); // H
        session.playMove(1, 1); // AI
        session.playMove(0, 2); // H wins immediately (5 moves)

        assertEquals(GameStatus.X_WON, session.getStatus());
        assertTrue(session.undo());
        assertEquals(4, session.getAppliedMoveCount());
        assertEquals(GameStatus.IN_PROGRESS, session.getStatus());
        assertEquals(Mark.X, session.getCurrentTurn());
    }
}
