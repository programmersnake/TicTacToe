package com.dkostin.tictactoe.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Encapsulated N-by-N Tic-Tac-Toe board governed by {@link BoardRules}.
 * All query methods are strictly side-effect-free and idempotent.
 */
public final class Board {

    private final BoardRules rules;
    private final Mark[][] grid;
    private int moveCount;

    public Board(BoardRules rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
        int n = rules.size();
        this.grid = new Mark[n][n];
        for (int r = 0; r < n; r++) {
            Arrays.fill(this.grid[r], Mark.EMPTY);
        }
        this.moveCount = 0;
    }

    public Board(int size, int winLength) {
        this(new BoardRules(size, winLength));
    }

    private Board(Board source) {
        this.rules = source.rules;
        int n = source.rules.size();
        this.grid = new Mark[n][n];
        for (int r = 0; r < n; r++) {
            System.arraycopy(source.grid[r], 0, this.grid[r], 0, n);
        }
        this.moveCount = source.moveCount;
    }

    public Board copy() {
        return new Board(this);
    }

    public BoardRules getRules() {
        return rules;
    }

    public int getSize() {
        return rules.size();
    }

    public int getWinLength() {
        return rules.winLength();
    }

    public int getMoveCount() {
        return moveCount;
    }

    public boolean isEmpty() {
        return moveCount == 0;
    }

    public boolean isFull() {
        return moveCount >= rules.totalCells();
    }

    public boolean isInBounds(int row, int col) {
        int n = rules.size();
        return row >= 0 && row < n && col >= 0 && col < n;
    }

    public boolean isValidMove(int row, int col) {
        return isInBounds(row, col) && grid[row][col] == Mark.EMPTY;
    }

    public Mark getCell(int row, int col) {
        if (!isInBounds(row, col)) {
            throw new InvalidMoveException(
                MoveRejectionReason.OUT_OF_BOUNDS,
                "Cell (" + row + ", " + col + ") is outside " + rules.size() + "x" + rules.size() + " board"
            );
        }
        return grid[row][col];
    }

    public List<CellPos> getEmptyCells() {
        int n = rules.size();
        List<CellPos> empty = new ArrayList<>(rules.totalCells() - moveCount);
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                if (grid[r][c] == Mark.EMPTY) {
                    empty.add(new CellPos(r, c));
                }
            }
        }
        return List.copyOf(empty);
    }

    /**
     * Returns a new {@link Board} with the given move applied, leaving this board unmodified.
     */
    public Board withMove(int row, int col, Mark mark) {
        Board next = copy();
        next.placeMark(row, col, mark);
        return next;
    }

    /**
     * Mutates this board instance in place; intended for internal engine state and AI search scratch boards.
     */
    public void placeMark(int row, int col, Mark mark) {
        if (mark == null || !mark.isOccupied()) {
            throw new IllegalArgumentException("Mark must be X or O");
        }
        if (!isInBounds(row, col)) {
            throw new InvalidMoveException(
                MoveRejectionReason.OUT_OF_BOUNDS,
                "Cannot place mark at out-of-bounds cell (" + row + ", " + col + ")"
            );
        }
        if (grid[row][col] != Mark.EMPTY) {
            throw new InvalidMoveException(
                MoveRejectionReason.CELL_OCCUPIED,
                "Cell (" + row + ", " + col + ") is already occupied by " + grid[row][col]
            );
        }
        grid[row][col] = mark;
        moveCount++;
    }

    /**
     * Clears an occupied cell; intended for AI make/unmake search on a scratch board copy.
     */
    public void clearCell(int row, int col) {
        if (!isInBounds(row, col)) {
            throw new InvalidMoveException(
                MoveRejectionReason.OUT_OF_BOUNDS,
                "Cannot clear out-of-bounds cell (" + row + ", " + col + ")"
            );
        }
        if (grid[row][col] != Mark.EMPTY) {
            grid[row][col] = Mark.EMPTY;
            moveCount--;
        }
    }

    /**
     * Scans the entire board in deterministic order for any {@code winLength} consecutive matching marks.
     */
    public Optional<WinningLine> findWinningLine() {
        int n = rules.size();
        int k = rules.winLength();
        for (WinDirection dir : WinDirection.values()) {
            int dr = dir.dRow();
            int dc = dir.dCol();
            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    int endR = r + (k - 1) * dr;
                    int endC = c + (k - 1) * dc;
                    if (!isInBounds(endR, endC)) {
                        continue;
                    }
                    Mark first = grid[r][c];
                    if (first == Mark.EMPTY) {
                        continue;
                    }
                    boolean matched = true;
                    for (int step = 1; step < k; step++) {
                        if (grid[r + step * dr][c + step * dc] != first) {
                            matched = false;
                            break;
                        }
                    }
                    if (matched) {
                        List<CellPos> cells = new ArrayList<>(k);
                        for (int step = 0; step < k; step++) {
                            cells.add(new CellPos(r + step * dr, c + step * dc));
                        }
                        return Optional.of(new WinningLine(first, cells, dir));
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Fast O(k) check for a winning line passing through {@code (lastRow, lastCol)}.
     */
    public Optional<WinningLine> findWinningLineFrom(int lastRow, int lastCol) {
        if (!isInBounds(lastRow, lastCol)) {
            return Optional.empty();
        }
        Mark target = grid[lastRow][lastCol];
        if (target == Mark.EMPTY) {
            return Optional.empty();
        }
        int k = rules.winLength();

        for (WinDirection dir : WinDirection.values()) {
            int dr = dir.dRow();
            int dc = dir.dCol();

            int neg = 0;
            while (isInBounds(lastRow - (neg + 1) * dr, lastCol - (neg + 1) * dc)
                    && grid[lastRow - (neg + 1) * dr][lastCol - (neg + 1) * dc] == target) {
                neg++;
            }

            int pos = 0;
            while (isInBounds(lastRow + (pos + 1) * dr, lastCol + (pos + 1) * dc)
                    && grid[lastRow + (pos + 1) * dr][lastCol + (pos + 1) * dc] == target) {
                pos++;
            }

            int span = neg + 1 + pos;
            if (span >= k) {
                int startR = lastRow - neg * dr;
                int startC = lastCol - neg * dc;
                List<CellPos> cells = new ArrayList<>(k);
                for (int step = 0; step < k; step++) {
                    cells.add(new CellPos(startR + step * dr, startC + step * dc));
                }
                return Optional.of(new WinningLine(target, cells, dir));
            }
        }
        return Optional.empty();
    }

    /**
     * Evaluates the match status purely from board contents.
     * Winning line takes priority over a full board (last-move win on the final cell is a WIN, not a DRAW).
     */
    public GameStatus evaluateStatus() {
        Optional<WinningLine> win = findWinningLine();
        if (win.isPresent()) {
            return GameStatus.fromWinner(win.get().winner());
        }
        return isFull() ? GameStatus.DRAW : GameStatus.IN_PROGRESS;
    }

    /**
     * Returns {@code true} if at least one contiguous {@code winLength} window remains unblocked
     * (does not contain both X and O). Useful for analytical dead-board detection.
     */
    public boolean hasAnyPotentialWinningLine() {
        int n = rules.size();
        int k = rules.winLength();
        for (WinDirection dir : WinDirection.values()) {
            int dr = dir.dRow();
            int dc = dir.dCol();
            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    int endR = r + (k - 1) * dr;
                    int endC = c + (k - 1) * dc;
                    if (!isInBounds(endR, endC)) {
                        continue;
                    }
                    boolean hasX = false;
                    boolean hasO = false;
                    for (int step = 0; step < k; step++) {
                        Mark cell = grid[r + step * dr][c + step * dc];
                        if (cell == Mark.X) {
                            hasX = true;
                        } else if (cell == Mark.O) {
                            hasO = true;
                        }
                        if (hasX && hasO) {
                            break;
                        }
                    }
                    if (!(hasX && hasO)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Compact deterministic string key representing current board contents (e.g., for memoization/tests).
     */
    public String toCompactKey() {
        int n = rules.size();
        StringBuilder sb = new StringBuilder(n * n);
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                sb.append(switch (grid[r][c]) {
                    case EMPTY -> '.';
                    case X -> 'X';
                    case O -> 'O';
                });
            }
        }
        return sb.toString();
    }
}
