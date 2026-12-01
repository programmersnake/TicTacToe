package com.dkostin.tictactoe.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class BoardWinAndDrawTest {

    @ParameterizedTest
    @CsvSource({
        "0,0, 0,1, 0,2, HORIZONTAL",
        "1,0, 1,1, 1,2, HORIZONTAL",
        "2,0, 2,1, 2,2, HORIZONTAL",
        "0,0, 1,0, 2,0, VERTICAL",
        "0,1, 1,1, 2,1, VERTICAL",
        "0,2, 1,2, 2,2, VERTICAL",
        "0,0, 1,1, 2,2, MAIN_DIAGONAL",
        "0,2, 1,1, 2,0, ANTI_DIAGONAL"
    })
    void detectsAllEightWinningLinesOn3x3ForBothMarks(
            int r1, int c1, int r2, int c2, int r3, int c3, WinDirection expectedDir) {
        for (Mark mark : List.of(Mark.X, Mark.O)) {
            Board board = new Board(3, 3);
            board.placeMark(r1, c1, mark);
            board.placeMark(r2, c2, mark);
            board.placeMark(r3, c3, mark);

            Optional<WinningLine> win = board.findWinningLine();
            assertTrue(win.isPresent(), "Expected win for " + mark + " in " + expectedDir);
            assertEquals(mark, win.get().winner());
            assertEquals(expectedDir, win.get().direction());
            assertEquals(3, win.get().cells().size());
            assertEquals(GameStatus.fromWinner(mark), board.evaluateStatus());
        }
    }

    @Test
    void detectsWinsOnLargerBoardsAcrossAllOrientations() {
        // 4x4 (k=4) horizontal
        Board b4 = new Board(4, 4);
        for (int c = 0; c < 4; c++) {
            b4.placeMark(2, c, Mark.X);
        }
        assertEquals(GameStatus.X_WON, b4.evaluateStatus());
        assertEquals(WinDirection.HORIZONTAL, b4.findWinningLine().orElseThrow().direction());

        // 5x5 (k=4) offset main diagonal
        Board b5 = new Board(5, 4);
        b5.placeMark(1, 0, Mark.O);
        b5.placeMark(2, 1, Mark.O);
        b5.placeMark(3, 2, Mark.O);
        b5.placeMark(4, 3, Mark.O);
        assertEquals(GameStatus.O_WON, b5.evaluateStatus());
        assertEquals(WinDirection.MAIN_DIAGONAL, b5.findWinningLine().orElseThrow().direction());

        // 6x6 (k=4) offset anti-diagonal
        Board b6 = new Board(6, 4);
        b6.placeMark(1, 5, Mark.X);
        b6.placeMark(2, 4, Mark.X);
        b6.placeMark(3, 3, Mark.X);
        b6.placeMark(4, 2, Mark.X);
        assertEquals(GameStatus.X_WON, b6.evaluateStatus());
        assertEquals(WinDirection.ANTI_DIAGONAL, b6.findWinningLine().orElseThrow().direction());

        // 7x7 (k=5) vertical
        Board b7 = new Board(7, 5);
        for (int r = 2; r < 7; r++) {
            b7.placeMark(r, 6, Mark.O);
        }
        assertEquals(GameStatus.O_WON, b7.evaluateStatus());
        assertEquals(WinDirection.VERTICAL, b7.findWinningLine().orElseThrow().direction());
    }

    @Test
    void doesNotReportWinForShortOrInterruptedSequences() {
        Board board = new Board(5, 4);
        board.placeMark(0, 0, Mark.X);
        board.placeMark(0, 1, Mark.X);
        board.placeMark(0, 2, Mark.O);
        board.placeMark(0, 3, Mark.X);
        board.placeMark(0, 4, Mark.X);

        assertTrue(board.findWinningLine().isEmpty());
        assertEquals(GameStatus.IN_PROGRESS, board.evaluateStatus());
    }

    @Test
    void detectsDrawOnFull3x3And4x4Boards() {
        // X O X / X O O / O X X
        Board b3 = new Board(3, 3);
        Mark[][] pattern3 = {
            {Mark.X, Mark.O, Mark.X},
            {Mark.X, Mark.O, Mark.O},
            {Mark.O, Mark.X, Mark.X}
        };
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                b3.placeMark(r, c, pattern3[r][c]);
            }
        }
        assertTrue(b3.isFull());
        assertTrue(b3.findWinningLine().isEmpty());
        assertEquals(GameStatus.DRAW, b3.evaluateStatus());

        // 4x4 alternating draw pattern with no 4-in-a-row
        Board b4 = new Board(4, 4);
        Mark[][] pattern4 = {
            {Mark.X, Mark.O, Mark.X, Mark.O},
            {Mark.X, Mark.O, Mark.X, Mark.O},
            {Mark.O, Mark.X, Mark.O, Mark.X},
            {Mark.O, Mark.X, Mark.O, Mark.X}
        };
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                b4.placeMark(r, c, pattern4[r][c]);
            }
        }
        assertTrue(b4.isFull());
        assertTrue(b4.findWinningLine().isEmpty());
        assertEquals(GameStatus.DRAW, b4.evaluateStatus());
    }

    @Test
    void lastMoveWinOnFullBoardIsWinNotDraw() {
        // 3x3: X wins on 9th cell (2, 2)
        // X O X
        // O O X
        // X X [X]
        Board b3 = new Board(3, 3);
        Mark[][] beforeFinal = {
            {Mark.X, Mark.O, Mark.X},
            {Mark.O, Mark.O, Mark.X},
            {Mark.X, Mark.X, Mark.EMPTY}
        };
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (beforeFinal[r][c].isOccupied()) {
                    b3.placeMark(r, c, beforeFinal[r][c]);
                }
            }
        }
        b3.placeMark(2, 2, Mark.X);
        assertTrue(b3.isFull());
        assertEquals(GameStatus.X_WON, b3.evaluateStatus());

        // 4x4: O wins on 16th cell (3, 3) along row 3
        Board b4 = new Board(4, 4);
        Mark[][] p4 = {
            {Mark.X, Mark.O, Mark.X, Mark.X},
            {Mark.X, Mark.X, Mark.O, Mark.O},
            {Mark.O, Mark.X, Mark.O, Mark.X},
            {Mark.O, Mark.O, Mark.O, Mark.EMPTY}
        };
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                if (p4[r][c].isOccupied()) {
                    b4.placeMark(r, c, p4[r][c]);
                }
            }
        }
        b4.placeMark(3, 3, Mark.O);
        assertTrue(b4.isFull());
        assertEquals(GameStatus.O_WON, b4.evaluateStatus());
    }

    @Test
    void evaluateStatusIsPureAndIdempotentAcrossRepeatedCalls() {
        Board board = new Board(3, 3);
        board.placeMark(0, 0, Mark.X);
        board.placeMark(1, 1, Mark.O);

        for (int i = 0; i < 20; i++) {
            assertEquals(GameStatus.IN_PROGRESS, board.evaluateStatus());
            assertTrue(board.findWinningLine().isEmpty());
            assertEquals(2, board.getMoveCount());
        }
    }

    @Test
    void detectsAnalyticallyDeadPositionBeforeBoardIsFull() {
        // Every one of the 8 winning lines already contains both X and O,
        // even though cell (2, 2) is still empty.
        Board board = new Board(3, 3);
        Mark[][] trulyDead = {
            {Mark.X, Mark.O, Mark.X},
            {Mark.X, Mark.O, Mark.O},
            {Mark.O, Mark.X, Mark.EMPTY}
        };
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (trulyDead[r][c].isOccupied()) {
                    board.placeMark(r, c, trulyDead[r][c]);
                }
            }
        }
        assertFalse(board.isFull());
        assertFalse(board.hasAnyPotentialWinningLine());
    }

    @Test
    void rejectsInvalidBoardRuleDimensions() {
        assertThrows(IllegalArgumentException.class, () -> new BoardRules(2, 3));
        assertThrows(IllegalArgumentException.class, () -> new BoardRules(8, 3));
        assertThrows(IllegalArgumentException.class, () -> new BoardRules(3, 2));
        assertThrows(IllegalArgumentException.class, () -> new BoardRules(4, 5));
    }
}
