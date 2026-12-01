package com.dkostin.tictactoe.engine;

import com.dkostin.tictactoe.model.Board;
import com.dkostin.tictactoe.model.BoardRules;
import com.dkostin.tictactoe.model.CellPos;
import com.dkostin.tictactoe.model.GameMode;
import com.dkostin.tictactoe.model.GameStatus;
import com.dkostin.tictactoe.model.InvalidMoveException;
import com.dkostin.tictactoe.model.Mark;
import com.dkostin.tictactoe.model.MoveRecord;
import com.dkostin.tictactoe.model.MoveRejectionReason;
import com.dkostin.tictactoe.model.MoveResult;
import com.dkostin.tictactoe.model.PlayerProfile;
import com.dkostin.tictactoe.model.SeriesScore;
import com.dkostin.tictactoe.model.WinningLine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Pure-Java match engine managing turn progression, rule enforcement,
 * smart undo/redo timelines, and multi-round series scoring.
 */
public final class GameSession {

    private final BoardRules rules;
    private final GameMode mode;
    private PlayerProfile playerX;
    private PlayerProfile playerO;

    private Board board;
    private Mark currentTurn;
    private GameStatus status;
    private WinningLine winningLine;

    private final List<MoveRecord> timeline = new ArrayList<>();
    private int cursor = 0;

    private SeriesScore seriesScore = SeriesScore.initial();
    private SeriesScore preTerminalSeriesScore = SeriesScore.initial();
    private boolean roundRecordedInSeries = false;

    public GameSession(
            BoardRules rules,
            GameMode mode,
            PlayerProfile playerX,
            PlayerProfile playerO) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.mode = Objects.requireNonNull(mode, "mode");
        this.playerX = Objects.requireNonNull(playerX, "playerX");
        this.playerO = Objects.requireNonNull(playerO, "playerO");
        if (playerX.mark() != Mark.X || playerO.mark() != Mark.O) {
            throw new IllegalArgumentException("playerX must use Mark.X and playerO must use Mark.O");
        }
        resetBoardState();
    }

    public static GameSession humanVsHuman(BoardRules rules, String xName, String oName) {
        return new GameSession(
            rules,
            GameMode.HUMAN_VS_HUMAN,
            PlayerProfile.human(xName, Mark.X, "Player 1"),
            PlayerProfile.human(oName, Mark.O, "Player 2")
        );
    }

    public MoveResult playMove(int row, int col) {
        if (status.isTerminal()) {
            return MoveResult.rejected(MoveRejectionReason.GAME_ALREADY_OVER, status, winningLine);
        }
        if (!board.isInBounds(row, col)) {
            return MoveResult.rejected(MoveRejectionReason.OUT_OF_BOUNDS, status, winningLine);
        }
        if (!board.isValidMove(row, col)) {
            return MoveResult.rejected(MoveRejectionReason.CELL_OCCUPIED, status, winningLine);
        }

        if (cursor < timeline.size()) {
            timeline.subList(cursor, timeline.size()).clear();
        }

        PlayerProfile activePlayer = getCurrentPlayer();
        MoveRecord move = new MoveRecord(
            cursor + 1,
            currentTurn,
            activePlayer.name(),
            new CellPos(row, col)
        );
        board.placeMark(row, col, currentTurn);
        timeline.add(move);
        cursor++;

        Optional<WinningLine> win = board.findWinningLineFrom(row, col);
        if (win.isPresent()) {
            winningLine = win.get();
            status = GameStatus.fromWinner(winningLine.winner());
            recordTerminalOutcomeIfNeeded();
        } else if (board.isFull()) {
            winningLine = null;
            status = GameStatus.DRAW;
            recordTerminalOutcomeIfNeeded();
        } else {
            winningLine = null;
            status = GameStatus.IN_PROGRESS;
            currentTurn = currentTurn.opposite();
        }

        return MoveResult.accepted(move, status, winningLine);
    }

    public MoveResult playMoveOrThrow(int row, int col) {
        MoveResult result = playMove(row, col);
        if (!result.accepted()) {
            throw new InvalidMoveException(
                result.rejectionReason(),
                result.rejectionReason().message() + " at (" + row + ", " + col + ")"
            );
        }
        return result;
    }

    public boolean canUndoSingleMove() {
        return cursor > 0;
    }

    public boolean undoSingleMove() {
        if (!canUndoSingleMove()) {
            return false;
        }
        rebuildToCursor(cursor - 1);
        return true;
    }

    public boolean canRedoSingleMove() {
        return cursor < timeline.size();
    }

    public boolean redoSingleMove() {
        if (!canRedoSingleMove()) {
            return false;
        }
        rebuildToCursor(cursor + 1);
        return true;
    }

    /**
     * Mode-aware undo capability:
     * in Human vs AI, requires at least one human move already played in the active branch.
     */
    public boolean canUndo() {
        if (mode == GameMode.HUMAN_VS_HUMAN) {
            return canUndoSingleMove();
        }
        return findLastAppliedHumanMoveIndex() >= 0;
    }

    /**
     * Mode-aware undo:
     * steps back 1 ply in Human vs Human, or back to just before the most recent human move in Human vs AI.
     */
    public boolean undo() {
        if (!canUndo()) {
            return false;
        }
        if (mode == GameMode.HUMAN_VS_HUMAN) {
            return undoSingleMove();
        }
        int lastHumanIdx = findLastAppliedHumanMoveIndex();
        if (lastHumanIdx < 0) {
            return false;
        }
        rebuildToCursor(lastHumanIdx);
        return true;
    }

    public boolean canRedo() {
        return canRedoSingleMove();
    }

    /**
     * Mode-aware redo:
     * steps forward 1 ply in Human vs Human, or through the next human move and any immediate AI reply.
     */
    public boolean redo() {
        if (!canRedo()) {
            return false;
        }
        if (mode == GameMode.HUMAN_VS_HUMAN) {
            return redoSingleMove();
        }

        int target = cursor;
        if (target < timeline.size()) {
            target++;
        }
        while (target < timeline.size() && getPlayer(timeline.get(target).mark()).ai()) {
            target++;
        }
        rebuildToCursor(target);
        return true;
    }

    public void startNewRound(boolean swapMarks) {
        if (swapMarks) {
            PlayerProfile oldX = this.playerX;
            PlayerProfile oldO = this.playerO;
            this.playerX = oldO.withMark(Mark.X);
            this.playerO = oldX.withMark(Mark.O);
            this.seriesScore = this.seriesScore.swapped();
        }
        resetBoardState();
    }

    public BoardRules getRules() {
        return rules;
    }

    public GameMode getMode() {
        return mode;
    }

    public PlayerProfile getPlayerX() {
        return playerX;
    }

    public PlayerProfile getPlayerO() {
        return playerO;
    }

    public PlayerProfile getPlayer(Mark mark) {
        return switch (mark) {
            case X -> playerX;
            case O -> playerO;
            case EMPTY -> throw new IllegalArgumentException("EMPTY has no associated player");
        };
    }

    public PlayerProfile getCurrentPlayer() {
        return getPlayer(currentTurn);
    }

    public boolean isAiTurn() {
        return status == GameStatus.IN_PROGRESS && getCurrentPlayer().ai();
    }

    public Mark getCurrentTurn() {
        return currentTurn;
    }

    public GameStatus getStatus() {
        return status;
    }

    public Optional<WinningLine> getWinningLine() {
        return Optional.ofNullable(winningLine);
    }

    public Board getBoardSnapshot() {
        return board.copy();
    }

    public List<MoveRecord> getAppliedMoves() {
        return List.copyOf(timeline.subList(0, cursor));
    }

    public Optional<MoveRecord> getLastAppliedMove() {
        if (cursor <= 0) {
            return Optional.empty();
        }
        return Optional.of(timeline.get(cursor - 1));
    }

    public int getAppliedMoveCount() {
        return cursor;
    }

    public int getTimelineSize() {
        return timeline.size();
    }

    public SeriesScore getSeriesScore() {
        return seriesScore;
    }

    public boolean isBoardAnalyticallyDead() {
        return status == GameStatus.IN_PROGRESS && !board.hasAnyPotentialWinningLine();
    }

    private void resetBoardState() {
        this.board = new Board(rules);
        this.currentTurn = Mark.X;
        this.status = GameStatus.IN_PROGRESS;
        this.winningLine = null;
        this.timeline.clear();
        this.cursor = 0;
        this.preTerminalSeriesScore = this.seriesScore;
        this.roundRecordedInSeries = false;
    }

    private int findLastAppliedHumanMoveIndex() {
        for (int i = cursor - 1; i >= 0; i--) {
            if (!getPlayer(timeline.get(i).mark()).ai()) {
                return i;
            }
        }
        return -1;
    }

    private void rebuildToCursor(int targetCursor) {
        Board rebuilt = new Board(rules);
        WinningLine foundWin = null;
        for (int i = 0; i < targetCursor; i++) {
            MoveRecord move = timeline.get(i);
            rebuilt.placeMark(move.position().row(), move.position().col(), move.mark());
            if (i == targetCursor - 1) {
                foundWin = rebuilt.findWinningLineFrom(move.position().row(), move.position().col()).orElse(null);
            }
        }
        this.board = rebuilt;
        this.cursor = targetCursor;

        if (foundWin != null) {
            this.winningLine = foundWin;
            this.status = GameStatus.fromWinner(foundWin.winner());
            this.currentTurn = foundWin.winner();
            recordTerminalOutcomeIfNeeded();
        } else if (rebuilt.isFull()) {
            this.winningLine = null;
            this.status = GameStatus.DRAW;
            this.currentTurn = (targetCursor % 2 == 0) ? Mark.X : Mark.O;
            recordTerminalOutcomeIfNeeded();
        } else {
            this.winningLine = null;
            this.status = GameStatus.IN_PROGRESS;
            this.currentTurn = (targetCursor % 2 == 0) ? Mark.X : Mark.O;
            rollbackTerminalOutcomeIfNeeded();
        }
    }

    private void recordTerminalOutcomeIfNeeded() {
        if (!roundRecordedInSeries && status.isTerminal()) {
            preTerminalSeriesScore = seriesScore;
            seriesScore = seriesScore.recordOutcome(status);
            roundRecordedInSeries = true;
        }
    }

    private void rollbackTerminalOutcomeIfNeeded() {
        if (roundRecordedInSeries) {
            seriesScore = preTerminalSeriesScore;
            roundRecordedInSeries = false;
        }
    }
}
