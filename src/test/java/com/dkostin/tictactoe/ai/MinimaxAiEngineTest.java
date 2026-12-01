package com.dkostin.tictactoe.ai;

import com.dkostin.tictactoe.model.Board;
import com.dkostin.tictactoe.model.CellPos;
import com.dkostin.tictactoe.model.Difficulty;
import com.dkostin.tictactoe.model.GameStatus;
import com.dkostin.tictactoe.model.Mark;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MinimaxAiEngineTest {

    @Test
    void takesImmediateWinningMoveAcrossBoardSizes() {
        MinimaxAiEngine ai = new MinimaxAiEngine(new Random(42));

        // 3x3 immediate win
        Board b3 = new Board(3, 3);
        b3.placeMark(0, 0, Mark.O);
        b3.placeMark(0, 1, Mark.O);
        b3.placeMark(1, 1, Mark.X);
        b3.placeMark(2, 2, Mark.X);
        assertEquals(new CellPos(0, 2), ai.chooseMove(b3, Mark.O, Difficulty.UNBEATABLE));

        // 5x5 (4-to-win) immediate win
        Board b5 = new Board(5, 4);
        b5.placeMark(2, 1, Mark.X);
        b5.placeMark(2, 2, Mark.X);
        b5.placeMark(2, 3, Mark.X);
        b5.placeMark(0, 0, Mark.O);
        b5.placeMark(1, 0, Mark.O);
        CellPos move5 = ai.chooseMove(b5, Mark.X, Difficulty.UNBEATABLE);
        assertTrue(move5.equals(new CellPos(2, 0)) || move5.equals(new CellPos(2, 4)));
    }

    @Test
    void blocksImmediateOpponentThreatAcrossBoardSizes() {
        MinimaxAiEngine ai = new MinimaxAiEngine(new Random(42));

        // 3x3 block
        Board b3 = new Board(3, 3);
        b3.placeMark(0, 0, Mark.X);
        b3.placeMark(0, 2, Mark.X);
        b3.placeMark(1, 1, Mark.O);
        assertEquals(new CellPos(0, 1), ai.chooseMove(b3, Mark.O, Difficulty.UNBEATABLE));

        // 4x4 block
        Board b4 = new Board(4, 4);
        b4.placeMark(0, 0, Mark.X);
        b4.placeMark(1, 1, Mark.X);
        b4.placeMark(2, 2, Mark.X);
        b4.placeMark(0, 3, Mark.O);
        b4.placeMark(1, 3, Mark.O);
        assertEquals(new CellPos(3, 3), ai.chooseMove(b4, Mark.O, Difficulty.UNBEATABLE));
    }

    @Test
    void defendsClassicOppositeCornerForkOn3x3() {
        // Regression test: old hardcoded AI grabbed a corner here and lost to a fork.
        MinimaxAiEngine ai = new MinimaxAiEngine(new Random(7));
        Board board = new Board(3, 3);
        board.placeMark(0, 0, Mark.X);
        board.placeMark(1, 1, Mark.O);
        board.placeMark(2, 2, Mark.X);

        CellPos defense = ai.chooseMove(board, Mark.O, Difficulty.UNBEATABLE);
        boolean isEdge = (defense.row() + defense.col()) % 2 == 1;
        assertTrue(isEdge, "Expected edge defense against opposite-corner fork, got " + defense);
    }

    @Test
    void unbeatable3x3NeverLosesFromAnyReachableStateAsXorO() {
        MinimaxAiEngine ai = new MinimaxAiEngine(new Random(1));

        Set<String> visitedAsX = new HashSet<>();
        verifyNeverLoses(new Board(3, 3), Mark.X, Mark.X, ai, visitedAsX);
        assertFalse(visitedAsX.isEmpty());

        Set<String> visitedAsO = new HashSet<>();
        verifyNeverLoses(new Board(3, 3), Mark.X, Mark.O, ai, visitedAsO);
        assertFalse(visitedAsO.isEmpty());
    }

    @Test
    void largerBoardsReturnValidMovesQuickly() {
        MinimaxAiEngine ai = new MinimaxAiEngine(new Random(99));

        Board b5 = new Board(5, 4);
        b5.placeMark(2, 2, Mark.X);
        CellPos m5 = ai.chooseMove(b5, Mark.O, Difficulty.UNBEATABLE);
        assertTrue(b5.isValidMove(m5.row(), m5.col()));

        Board b7 = new Board(7, 5);
        b7.placeMark(3, 3, Mark.X);
        b7.placeMark(3, 4, Mark.O);
        b7.placeMark(4, 3, Mark.X);
        CellPos m7 = ai.chooseMove(b7, Mark.O, Difficulty.UNBEATABLE);
        assertTrue(b7.isValidMove(m7.row(), m7.col()));
    }

    @Test
    void unbeatableOutperformsEasyOverSimulatedSeries() {
        MinimaxAiEngine strong = new MinimaxAiEngine(new Random(123));
        MinimaxAiEngine weak = new MinimaxAiEngine(new Random(456));

        int strongWins = 0;
        int weakWins = 0;
        for (int game = 0; game < 12; game++) {
            Board board = new Board(3, 3);
            Mark strongMark = (game % 2 == 0) ? Mark.X : Mark.O;
            Mark turn = Mark.X;

            while (board.evaluateStatus() == GameStatus.IN_PROGRESS) {
                CellPos move = (turn == strongMark)
                    ? strong.chooseMove(board, turn, Difficulty.UNBEATABLE)
                    : weak.chooseMove(board, turn, Difficulty.EASY);
                board.placeMark(move.row(), move.col(), turn);
                turn = turn.opposite();
            }

            GameStatus status = board.evaluateStatus();
            if (status == GameStatus.fromWinner(strongMark)) {
                strongWins++;
            } else if (status == GameStatus.fromWinner(strongMark.opposite())) {
                weakWins++;
            }
        }

        assertEquals(0, weakWins, "Unbeatable AI must never lose to Easy AI");
        assertTrue(strongWins >= 6, "Expected Unbeatable AI to win most games vs Easy, won " + strongWins);
    }

    private static void verifyNeverLoses(
            Board board, Mark turn, Mark aiMark, MinimaxAiEngine ai, Set<String> visited) {
        GameStatus status = board.evaluateStatus();
        if (status.isTerminal()) {
            assertNotEquals(
                GameStatus.fromWinner(aiMark.opposite()),
                status,
                "Unbeatable AI lost on board:\n" + board.toCompactKey()
            );
            return;
        }

        String stateKey = board.toCompactKey() + ":" + turn.symbol();
        if (!visited.add(stateKey)) {
            return;
        }

        if (turn == aiMark) {
            CellPos aiMove = ai.chooseMove(board, aiMark, Difficulty.UNBEATABLE);
            assertTrue(board.isValidMove(aiMove.row(), aiMove.col()));
            Board next = board.withMove(aiMove.row(), aiMove.col(), aiMark);
            verifyNeverLoses(next, turn.opposite(), aiMark, ai, visited);
        } else {
            List<CellPos> legalMoves = board.getEmptyCells();
            for (CellPos oppMove : legalMoves) {
                Board next = board.withMove(oppMove.row(), oppMove.col(), turn);
                verifyNeverLoses(next, turn.opposite(), aiMark, ai, visited);
            }
        }
    }
}
