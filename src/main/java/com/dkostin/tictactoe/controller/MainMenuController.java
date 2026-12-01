package com.dkostin.tictactoe.controller;

import com.dkostin.tictactoe.audio.SoundSynthesizer;
import com.dkostin.tictactoe.audio.SoundSynthesizer.SoundEffect;
import com.dkostin.tictactoe.config.UserPreferencesStore;
import com.dkostin.tictactoe.config.UserPreferencesStore.UserPreferences;
import com.dkostin.tictactoe.model.BoardRules;
import com.dkostin.tictactoe.model.GameConfig;
import com.dkostin.tictactoe.model.GameMode;
import com.dkostin.tictactoe.model.Mark;
import com.dkostin.tictactoe.model.PlayerProfile;
import com.dkostin.tictactoe.util.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

/**
 * Minimalist main menu controller displaying direct play modes,
 * a read-only summary of configured game settings, and navigation to Settings.
 */
public class MainMenuController {

    private final UserPreferencesStore preferencesStore = new UserPreferencesStore();
    private final SoundSynthesizer sound = SoundSynthesizer.getInstance();

    private UserPreferences currentPrefs;

    @FXML private AnchorPane rootPane;
    @FXML private Button playVsAiBtn;
    @FXML private Button playVsHumanBtn;
    @FXML private Label settingsSummaryPrimaryLabel;
    @FXML private Label settingsSummaryPlayersLabel;
    @FXML private Button settingsBtn;

    @FXML
    public void initialize() {
        currentPrefs = preferencesStore.load();
        sound.setMuted(currentPrefs.muted());
        settingsSummaryPrimaryLabel.setText(currentPrefs.summaryLine());
        settingsSummaryPlayersLabel.setText(
            currentPrefs.player1Name() + "  vs  " + currentPrefs.player2Name()
        );
    }

    @FXML
    void onPlayVsAi() {
        sound.play(SoundEffect.BUTTON_CLICK);
        BoardRules rules = currentPrefs.rules();
        PlayerProfile playerX;
        PlayerProfile playerO;
        if (currentPrefs.humanPlaysFirst()) {
            playerX = PlayerProfile.human(
                currentPrefs.player1Name(), Mark.X, GameConfig.DEFAULT_PLAYER_1_NAME
            );
            playerO = PlayerProfile.computer(
                GameConfig.DEFAULT_AI_NAME, Mark.O, currentPrefs.difficulty()
            );
        } else {
            playerX = PlayerProfile.computer(
                GameConfig.DEFAULT_AI_NAME, Mark.X, currentPrefs.difficulty()
            );
            playerO = PlayerProfile.human(
                currentPrefs.player1Name(), Mark.O, GameConfig.DEFAULT_PLAYER_1_NAME
            );
        }

        Stage stage = (Stage) rootPane.getScene().getWindow();
        SceneManager.<GameController>switchScene(
            stage,
            "GameView.fxml",
            controller -> controller.startMatch(rules, GameMode.HUMAN_VS_AI, playerX, playerO)
        );
    }

    @FXML
    void onPlayVsHuman() {
        sound.play(SoundEffect.BUTTON_CLICK);
        BoardRules rules = currentPrefs.rules();
        PlayerProfile playerX = PlayerProfile.human(
            currentPrefs.player1Name(), Mark.X, GameConfig.DEFAULT_PLAYER_1_NAME
        );
        PlayerProfile playerO = PlayerProfile.human(
            currentPrefs.player2Name(), Mark.O, GameConfig.DEFAULT_PLAYER_2_NAME
        );

        Stage stage = (Stage) rootPane.getScene().getWindow();
        SceneManager.<GameController>switchScene(
            stage,
            "GameView.fxml",
            controller -> controller.startMatch(rules, GameMode.HUMAN_VS_HUMAN, playerX, playerO)
        );
    }

    @FXML
    void onOpenSettings() {
        sound.play(SoundEffect.BUTTON_CLICK);
        Stage stage = (Stage) rootPane.getScene().getWindow();
        SceneManager.switchScene(stage, "SettingsView.fxml");
    }

    @FXML
    void onKeyPressed(KeyEvent event) {
        KeyCode code = event.getCode();
        if (code == KeyCode.ENTER) {
            onPlayVsAi();
            event.consume();
        } else if (code == KeyCode.S) {
            onOpenSettings();
            event.consume();
        }
    }
}
