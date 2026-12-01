package com.dkostin.tictactoe.controller;

import com.dkostin.tictactoe.ai.AiMoveSelector;
import com.dkostin.tictactoe.ai.MinimaxAiEngine;
import com.dkostin.tictactoe.audio.SoundSynthesizer;
import com.dkostin.tictactoe.audio.SoundSynthesizer.SoundEffect;
import com.dkostin.tictactoe.engine.GameSession;
import com.dkostin.tictactoe.model.Board;
import com.dkostin.tictactoe.model.BoardRules;
import com.dkostin.tictactoe.model.CellPos;
import com.dkostin.tictactoe.model.Difficulty;
import com.dkostin.tictactoe.model.GameConfig;
import com.dkostin.tictactoe.model.GameMode;
import com.dkostin.tictactoe.model.GameStatus;
import com.dkostin.tictactoe.model.Mark;
import com.dkostin.tictactoe.model.MoveRecord;
import com.dkostin.tictactoe.model.MoveResult;
import com.dkostin.tictactoe.model.PlayerProfile;
import com.dkostin.tictactoe.model.SeriesScore;
import com.dkostin.tictactoe.model.WinningLine;
import com.dkostin.tictactoe.render.BoardRenderer;
import com.dkostin.tictactoe.util.DisposableController;
import com.dkostin.tictactoe.util.SceneManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.Optional;

/**
 * Streamlined presentation controller for the active match board.
 * Keeps in-game controls focused on playing, Undo/Redo, and starting a New Round.
 */
public class GameController implements DisposableController {

    private static final double PLAYFIELD_INNER_SPAN = GameConfig.BOARD_VIEWPORT_SIZE - 32.0;

    private final AiMoveSelector aiEngine = new MinimaxAiEngine();
    private final SoundSynthesizer sound = SoundSynthesizer.getInstance();

    private GameSession session;
    private StackPane[][] cellViews;
    private double currentCellSize;
    private double currentCellGap;

    private long roundGeneration = 0L;
    private volatile boolean disposed = false;
    private boolean aiThinking = false;
    private CellPos lastAnimatedMovePos = null;

    @FXML private AnchorPane rootPane;
    @FXML private Button menuBtn;
    @FXML private Label matchInfoLabel;
    @FXML private Button undoBtn;
    @FXML private Button redoBtn;
    @FXML private Button newRoundBtn;

    @FXML private HBox playerXPill;
    @FXML private Label playerXNameLabel;
    @FXML private Label playerXScoreLabel;
    @FXML private Label statusBannerLabel;
    @FXML private Label drawsLabel;
    @FXML private HBox playerOPill;
    @FXML private Label playerONameLabel;
    @FXML private Label playerOScoreLabel;

    @FXML private StackPane playfieldContainer;
    @FXML private StackPane boardCanvasStack;
    @FXML private GridPane boardGrid;
    @FXML private Pane winOverlayPane;

    public void startMatch(
            BoardRules rules,
            GameMode mode,
            PlayerProfile playerX,
            PlayerProfile playerO) {
        this.disposed = false;
        this.session = new GameSession(rules, mode, playerX, playerO);
        this.roundGeneration++;
        this.aiThinking = false;
        this.lastAnimatedMovePos = null;

        buildBoardGrid();
        refreshAllUi(false);
        triggerAiMoveIfNeeded();
    }

    @Override
    public void dispose() {
        disposed = true;
        roundGeneration++;
    }

    @FXML
    void onUndo() {
        if (session == null || aiThinking || !session.canUndo()) {
            return;
        }
        roundGeneration++;
        lastAnimatedMovePos = null;
        if (session.undo()) {
            sound.play(SoundEffect.UNDO);
            refreshAllUi(false);
        }
    }

    @FXML
    void onRedo() {
        if (session == null || aiThinking || !session.canRedo()) {
            return;
        }
        roundGeneration++;
        lastAnimatedMovePos = null;
        if (session.redo()) {
            sound.play(SoundEffect.BUTTON_CLICK);
            refreshAllUi(false);
            if (!session.getStatus().isTerminal()) {
                triggerAiMoveIfNeeded();
            }
        }
    }

    @FXML
    void onNewRound() {
        if (session == null) {
            return;
        }
        sound.play(SoundEffect.BUTTON_CLICK);
        roundGeneration++;
        aiThinking = false;
        lastAnimatedMovePos = null;
        session.startNewRound(false);
        refreshAllUi(false);
        triggerAiMoveIfNeeded();
    }

    @FXML
    void onBackToMenu() {
        sound.play(SoundEffect.BUTTON_CLICK);
        Stage stage = (Stage) rootPane.getScene().getWindow();
        SceneManager.switchScene(stage, "MainMenu.fxml");
    }

    @FXML
    void onKeyPressed(KeyEvent event) {
        KeyCode code = event.getCode();
        if (code == KeyCode.U) {
            onUndo();
            event.consume();
        } else if (code == KeyCode.Y) {
            onRedo();
            event.consume();
        } else if (code == KeyCode.R) {
            onNewRound();
            event.consume();
        } else if (code == KeyCode.ESCAPE) {
            onBackToMenu();
            event.consume();
        }
    }

    private void buildBoardGrid() {
        int n = session.getRules().size();
        currentCellGap = Math.max(4.0, 12.0 - n);
        double totalGaps = (n - 1) * currentCellGap;
        currentCellSize = Math.floor((PLAYFIELD_INNER_SPAN - totalGaps) / n);
        double gridSpan = n * currentCellSize + totalGaps;

        boardGrid.getChildren().clear();
        boardGrid.setHgap(currentCellGap);
        boardGrid.setVgap(currentCellGap);
        boardGrid.setMinSize(gridSpan, gridSpan);
        boardGrid.setPrefSize(gridSpan, gridSpan);
        boardGrid.setMaxSize(gridSpan, gridSpan);

        winOverlayPane.getChildren().clear();
        winOverlayPane.setMinSize(gridSpan, gridSpan);
        winOverlayPane.setPrefSize(gridSpan, gridSpan);
        winOverlayPane.setMaxSize(gridSpan, gridSpan);

        boardCanvasStack.setMinSize(gridSpan, gridSpan);
        boardCanvasStack.setPrefSize(gridSpan, gridSpan);
        boardCanvasStack.setMaxSize(gridSpan, gridSpan);

        cellViews = new StackPane[n][n];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                final int row = r;
                final int col = c;
                StackPane cell = new StackPane();
                cell.setMinSize(currentCellSize, currentCellSize);
                cell.setPrefSize(currentCellSize, currentCellSize);
                cell.setMaxSize(currentCellSize, currentCellSize);
                cell.getStyleClass().add("board-cell");

                cell.setOnMouseClicked(e -> handleHumanCellClick(row, col));
                cell.setOnMouseEntered(e -> handleCellHoverEnter(cell, row, col));
                cell.setOnMouseExited(e -> handleCellHoverExit(cell, row, col));

                cellViews[r][c] = cell;
                boardGrid.add(cell, c, r);
            }
        }
    }

    private void handleHumanCellClick(int row, int col) {
        if (session == null || aiThinking || session.isAiTurn() || session.getStatus().isTerminal()) {
            return;
        }
        MoveResult result = session.playMove(row, col);
        if (!result.accepted()) {
            sound.play(SoundEffect.INVALID);
            return;
        }
        lastAnimatedMovePos = result.move().position();
        playMoveOrTerminalSound(result);
        refreshAllUi(true);

        if (!result.status().isTerminal()) {
            triggerAiMoveIfNeeded();
        }
    }

    private void handleCellHoverEnter(StackPane cell, int row, int col) {
        if (session == null || aiThinking || session.isAiTurn() || session.getStatus().isTerminal()) {
            return;
        }
        Board board = session.getBoardSnapshot();
        if (board.isValidMove(row, col)) {
            cell.getChildren().setAll(
                BoardRenderer.createMarkNode(session.getCurrentTurn(), currentCellSize, true)
            );
            cell.setStyle("-fx-cursor: hand;");
        }
    }

    private void handleCellHoverExit(StackPane cell, int row, int col) {
        if (session == null) {
            return;
        }
        cell.setStyle("");
        Board board = session.getBoardSnapshot();
        if (board.getCell(row, col) == Mark.EMPTY) {
            cell.getChildren().clear();
        }
    }

    private void triggerAiMoveIfNeeded() {
        if (session == null || !session.isAiTurn() || aiThinking) {
            return;
        }
        aiThinking = true;
        long gen = roundGeneration;
        Board snapshot = session.getBoardSnapshot();
        Mark aiMark = session.getCurrentTurn();
        Difficulty diff = session.getCurrentPlayer().difficulty();

        refreshStatusBanner();
        syncControlsState();

        Thread.ofVirtual().start(() -> {
            CellPos chosen = aiEngine.chooseMove(snapshot, aiMark, diff);
            Platform.runLater(() -> {
                if (disposed || gen != roundGeneration || session == null) {
                    aiThinking = false;
                    return;
                }
                aiThinking = false;
                if (!session.isAiTurn()) {
                    syncControlsState();
                    return;
                }
                MoveResult result = session.playMove(chosen.row(), chosen.col());
                if (result.accepted()) {
                    lastAnimatedMovePos = result.move().position();
                    playMoveOrTerminalSound(result);
                    refreshAllUi(true);
                } else {
                    refreshAllUi(false);
                }
            });
        });
    }

    private void playMoveOrTerminalSound(MoveResult result) {
        switch (result.status()) {
            case X_WON, O_WON -> sound.play(SoundEffect.WIN);
            case DRAW -> sound.play(SoundEffect.DRAW);
            case IN_PROGRESS -> sound.play(
                result.move().mark() == Mark.X ? SoundEffect.MOVE_X : SoundEffect.MOVE_O
            );
        }
    }

    private void refreshAllUi(boolean animateNewest) {
        renderBoardCells(animateNewest);
        renderWinOverlay(animateNewest);
        refreshScoreStrip();
        refreshStatusBanner();
        syncControlsState();
    }

    private void renderBoardCells(boolean animateNewest) {
        Board board = session.getBoardSnapshot();
        int n = board.getSize();
        Optional<WinningLine> winOpt = session.getWinningLine();
        Optional<MoveRecord> lastMoveOpt = session.getLastAppliedMove();
        CellPos lastPos = lastMoveOpt.map(MoveRecord::position).orElse(null);

        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                StackPane cell = cellViews[r][c];
                cell.setStyle("");
                cell.getStyleClass().removeAll("board-cell", "board-cell-last", "board-cell-win");

                boolean isWinCell = winOpt.isPresent() && winOpt.get().contains(r, c);
                boolean isLastCell = lastPos != null && lastPos.row() == r && lastPos.col() == c;

                if (isWinCell) {
                    cell.getStyleClass().add("board-cell-win");
                } else if (isLastCell) {
                    cell.getStyleClass().add("board-cell-last");
                } else {
                    cell.getStyleClass().add("board-cell");
                }

                Mark mark = board.getCell(r, c);
                if (mark.isOccupied()) {
                    Node markNode = BoardRenderer.createMarkNode(mark, currentCellSize, false);
                    cell.getChildren().setAll(markNode);
                    if (animateNewest && lastAnimatedMovePos != null
                            && lastAnimatedMovePos.row() == r && lastAnimatedMovePos.col() == c) {
                        BoardRenderer.playPopInAnimation(markNode);
                    }
                } else {
                    cell.getChildren().clear();
                }
            }
        }
    }

    private void renderWinOverlay(boolean animate) {
        WinningLine line = session.getWinningLine().orElse(null);
        BoardRenderer.renderWinningStrikeThrough(
            winOverlayPane,
            line,
            0.0,
            currentCellSize,
            currentCellGap,
            animate
        );
    }

    private void refreshScoreStrip() {
        if (session.getMode().isVsAi()) {
            Difficulty diff = session.getPlayerX().ai()
                ? session.getPlayerX().difficulty()
                : session.getPlayerO().difficulty();
            matchInfoLabel.setText(
                session.getRules().displayLabel() + "  •  vs " + diff.displayName() + " AI"
            );
        } else {
            matchInfoLabel.setText(session.getRules().displayLabel() + "  •  Human vs Human");
        }

        SeriesScore score = session.getSeriesScore();
        playerXNameLabel.setText(session.getPlayerX().name());
        playerXScoreLabel.setText(Integer.toString(score.xWins()));
        playerONameLabel.setText(session.getPlayerO().name());
        playerOScoreLabel.setText(Integer.toString(score.oWins()));
        drawsLabel.setText("Draws: " + score.draws());

        playerXPill.getStyleClass().removeAll("score-pill", "score-pill-active-x", "score-pill-active-o");
        playerOPill.getStyleClass().removeAll("score-pill", "score-pill-active-x", "score-pill-active-o");

        if (session.getStatus() == GameStatus.IN_PROGRESS) {
            if (session.getCurrentTurn() == Mark.X) {
                playerXPill.getStyleClass().add("score-pill-active-x");
                playerOPill.getStyleClass().add("score-pill");
            } else {
                playerXPill.getStyleClass().add("score-pill");
                playerOPill.getStyleClass().add("score-pill-active-o");
            }
        } else if (session.getStatus() == GameStatus.X_WON) {
            playerXPill.getStyleClass().add("score-pill-active-x");
            playerOPill.getStyleClass().add("score-pill");
        } else if (session.getStatus() == GameStatus.O_WON) {
            playerXPill.getStyleClass().add("score-pill");
            playerOPill.getStyleClass().add("score-pill-active-o");
        } else {
            playerXPill.getStyleClass().add("score-pill");
            playerOPill.getStyleClass().add("score-pill");
        }
    }

    private void refreshStatusBanner() {
        GameStatus status = session.getStatus();
        switch (status) {
            case X_WON -> {
                statusBannerLabel.setText(session.getPlayerX().name() + " Wins!");
                statusBannerLabel.setStyle("-fx-text-fill: #059669; -fx-font-size: 15px; -fx-font-weight: bold;");
            }
            case O_WON -> {
                statusBannerLabel.setText(session.getPlayerO().name() + " Wins!");
                statusBannerLabel.setStyle("-fx-text-fill: #059669; -fx-font-size: 15px; -fx-font-weight: bold;");
            }
            case DRAW -> {
                statusBannerLabel.setText("Draw Game");
                statusBannerLabel.setStyle("-fx-text-fill: #D97706; -fx-font-size: 15px; -fx-font-weight: bold;");
            }
            case IN_PROGRESS -> {
                if (aiThinking) {
                    statusBannerLabel.setText(session.getCurrentPlayer().name() + " is thinking...");
                    statusBannerLabel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 15px; -fx-font-weight: bold;");
                } else {
                    PlayerProfile current = session.getCurrentPlayer();
                    String color = current.mark() == Mark.X ? "#2563EB" : "#E11D48";
                    statusBannerLabel.setText(current.name() + "'s Turn");
                    statusBannerLabel.setStyle(
                        "-fx-text-fill: " + color + "; -fx-font-size: 15px; -fx-font-weight: bold;"
                    );
                }
            }
        }
    }

    private void syncControlsState() {
        if (session == null) {
            return;
        }
        undoBtn.setDisable(aiThinking || !session.canUndo());
        redoBtn.setDisable(aiThinking || !session.canRedo());
        newRoundBtn.setDisable(aiThinking);
    }
}
