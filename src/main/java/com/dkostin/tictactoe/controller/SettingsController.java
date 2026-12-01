package com.dkostin.tictactoe.controller;

import com.dkostin.tictactoe.audio.SoundSynthesizer;
import com.dkostin.tictactoe.audio.SoundSynthesizer.SoundEffect;
import com.dkostin.tictactoe.config.UserPreferencesStore;
import com.dkostin.tictactoe.config.UserPreferencesStore.UserPreferences;
import com.dkostin.tictactoe.model.BoardPreset;
import com.dkostin.tictactoe.model.BoardRules;
import com.dkostin.tictactoe.model.Difficulty;
import com.dkostin.tictactoe.model.GameConfig;
import com.dkostin.tictactoe.model.PlayerProfile;
import com.dkostin.tictactoe.util.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

/**
 * Controller for the dedicated Settings screen managing board rules,
 * AI difficulty, side selection, player names, and audio preferences.
 */
public class SettingsController {

    private final UserPreferencesStore preferencesStore = new UserPreferencesStore();
    private final SoundSynthesizer sound = SoundSynthesizer.getInstance();

    private Difficulty selectedDifficulty = Difficulty.MEDIUM;
    private boolean humanPlaysFirst = true;
    private int boardSize = 3;
    private int winLength = 3;
    private boolean muted = false;
    private boolean syncingCombo = false;

    @FXML private AnchorPane rootPane;
    @FXML private ComboBox<BoardPreset> presetComboBox;
    @FXML private Label boardSizeValueLabel;
    @FXML private Label winLengthValueLabel;

    @FXML private Button diffEasyBtn;
    @FXML private Button diffMediumBtn;
    @FXML private Button diffHardBtn;
    @FXML private Button diffUnbeatableBtn;
    @FXML private Label difficultyDescLabel;

    @FXML private Button sideXBtn;
    @FXML private Button sideOBtn;

    @FXML private TextField player1NameField;
    @FXML private TextField player2NameField;
    @FXML private Button soundToggleBtn;
    @FXML private Button saveBtn;

    @FXML
    public void initialize() {
        presetComboBox.getItems().setAll(BoardPreset.values());
        applyPreferences(preferencesStore.load());
    }

    @FXML
    void onPresetSelected() {
        if (syncingCombo) {
            return;
        }
        BoardPreset preset = presetComboBox.getValue();
        if (preset != null) {
            sound.play(SoundEffect.BUTTON_CLICK);
            boardSize = preset.rules().size();
            winLength = preset.rules().winLength();
            syncBoardUi();
        }
    }

    @FXML
    void onDecreaseBoardSize() {
        if (boardSize > GameConfig.MIN_BOARD_SIZE) {
            sound.play(SoundEffect.BUTTON_CLICK);
            boardSize--;
            if (winLength > boardSize) {
                winLength = boardSize;
            }
            syncBoardUi();
        }
    }

    @FXML
    void onIncreaseBoardSize() {
        if (boardSize < GameConfig.MAX_BOARD_SIZE) {
            sound.play(SoundEffect.BUTTON_CLICK);
            boardSize++;
            syncBoardUi();
        }
    }

    @FXML
    void onDecreaseWinLength() {
        if (winLength > GameConfig.MIN_WIN_LENGTH) {
            sound.play(SoundEffect.BUTTON_CLICK);
            winLength--;
            syncBoardUi();
        }
    }

    @FXML
    void onIncreaseWinLength() {
        if (winLength < boardSize) {
            sound.play(SoundEffect.BUTTON_CLICK);
            winLength++;
            syncBoardUi();
        }
    }

    @FXML
    void onSelectEasy() {
        selectDifficulty(Difficulty.EASY);
    }

    @FXML
    void onSelectMedium() {
        selectDifficulty(Difficulty.MEDIUM);
    }

    @FXML
    void onSelectHard() {
        selectDifficulty(Difficulty.HARD);
    }

    @FXML
    void onSelectUnbeatable() {
        selectDifficulty(Difficulty.UNBEATABLE);
    }

    @FXML
    void onSelectSideX() {
        sound.play(SoundEffect.BUTTON_CLICK);
        humanPlaysFirst = true;
        syncSideUi();
    }

    @FXML
    void onSelectSideO() {
        sound.play(SoundEffect.BUTTON_CLICK);
        humanPlaysFirst = false;
        syncSideUi();
    }

    @FXML
    void onToggleSound() {
        muted = !muted;
        sound.setMuted(muted);
        if (!muted) {
            sound.play(SoundEffect.BUTTON_CLICK);
        }
        syncSoundUi();
    }

    @FXML
    void onResetDefaults() {
        sound.play(SoundEffect.BUTTON_CLICK);
        applyPreferences(UserPreferences.defaults());
    }

    @FXML
    void onCancel() {
        sound.play(SoundEffect.BUTTON_CLICK);
        sound.setMuted(preferencesStore.load().muted());
        navigateToMainMenu();
    }

    @FXML
    void onSaveAndBack() {
        sound.play(SoundEffect.BUTTON_CLICK);
        String p1 = PlayerProfile.sanitizeName(
            player1NameField.getText(), GameConfig.DEFAULT_PLAYER_1_NAME
        );
        String p2 = PlayerProfile.sanitizeName(
            player2NameField.getText(), GameConfig.DEFAULT_PLAYER_2_NAME
        );
        preferencesStore.save(new UserPreferences(
            p1, p2, selectedDifficulty, boardSize, winLength, humanPlaysFirst, muted
        ));
        sound.setMuted(muted);
        navigateToMainMenu();
    }

    @FXML
    void onKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ESCAPE) {
            onCancel();
            event.consume();
        } else if (event.getCode() == KeyCode.ENTER
                && !player1NameField.isFocused() && !player2NameField.isFocused()) {
            onSaveAndBack();
            event.consume();
        }
    }

    private void applyPreferences(UserPreferences prefs) {
        selectedDifficulty = prefs.difficulty();
        humanPlaysFirst = prefs.humanPlaysFirst();
        boardSize = prefs.rules().size();
        winLength = prefs.rules().winLength();
        muted = prefs.muted();
        player1NameField.setText(prefs.player1Name());
        player2NameField.setText(prefs.player2Name());

        syncBoardUi();
        syncDifficultyUi();
        syncSideUi();
        syncSoundUi();
    }

    private void selectDifficulty(Difficulty difficulty) {
        sound.play(SoundEffect.BUTTON_CLICK);
        selectedDifficulty = difficulty;
        syncDifficultyUi();
    }

    private void syncBoardUi() {
        BoardRules rules = new BoardRules(boardSize, winLength);
        boardSizeValueLabel.setText(boardSize + "x" + boardSize);
        winLengthValueLabel.setText(Integer.toString(winLength));
        syncingCombo = true;
        presetComboBox.setValue(BoardPreset.findMatching(rules).orElse(null));
        syncingCombo = false;
    }

    private void syncDifficultyUi() {
        applySegStyle(diffEasyBtn, selectedDifficulty == Difficulty.EASY);
        applySegStyle(diffMediumBtn, selectedDifficulty == Difficulty.MEDIUM);
        applySegStyle(diffHardBtn, selectedDifficulty == Difficulty.HARD);
        applySegStyle(diffUnbeatableBtn, selectedDifficulty == Difficulty.UNBEATABLE);
        difficultyDescLabel.setText(selectedDifficulty.description());
    }

    private void syncSideUi() {
        applySegStyle(sideXBtn, humanPlaysFirst);
        applySegStyle(sideOBtn, !humanPlaysFirst);
    }

    private void syncSoundUi() {
        soundToggleBtn.setText(muted ? "Off" : "On");
        applySegStyle(soundToggleBtn, !muted);
    }

    private void navigateToMainMenu() {
        Stage stage = (Stage) rootPane.getScene().getWindow();
        SceneManager.switchScene(stage, "MainMenu.fxml");
    }

    private static void applySegStyle(Button btn, boolean active) {
        btn.getStyleClass().removeAll("seg-btn", "seg-btn-active");
        btn.getStyleClass().add(active ? "seg-btn-active" : "seg-btn");
    }
}
