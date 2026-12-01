package com.dkostin.tictactoe.config;

import com.dkostin.tictactoe.model.BoardRules;
import com.dkostin.tictactoe.model.Difficulty;
import com.dkostin.tictactoe.model.GameConfig;
import com.dkostin.tictactoe.model.PlayerProfile;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.Properties;

/**
 * Persists user setup preferences (player names, board rules, AI difficulty, side, and audio mute)
 * in {@code ~/.tictactoe/preferences.properties}.
 */
@Slf4j
public class UserPreferencesStore {

    public record UserPreferences(
            String player1Name,
            String player2Name,
            Difficulty difficulty,
            int boardSize,
            int winLength,
            boolean humanPlaysFirst,
            boolean muted) {

        public static UserPreferences defaults() {
            return new UserPreferences(
                GameConfig.DEFAULT_PLAYER_1_NAME,
                GameConfig.DEFAULT_PLAYER_2_NAME,
                Difficulty.MEDIUM,
                3,
                3,
                true,
                false
            );
        }

        public BoardRules rules() {
            try {
                return new BoardRules(boardSize, winLength);
            } catch (IllegalArgumentException e) {
                return BoardRules.classic();
            }
        }

        public String summaryLine() {
            String side = humanPlaysFirst ? "X" : "O";
            return boardSize + "x" + boardSize + " (" + winLength + " in a row)"
                + "  •  AI: " + difficulty.displayName()
                + "  •  Play as " + side;
        }
    }

    private final Path prefsFile;

    public UserPreferencesStore() {
        this(Paths.get(System.getProperty("user.home"), ".tictactoe", "preferences.properties"));
    }

    public UserPreferencesStore(Path prefsFile) {
        this.prefsFile = Objects.requireNonNull(prefsFile, "prefsFile");
    }

    public UserPreferences load() {
        UserPreferences defaults = UserPreferences.defaults();
        if (!Files.isRegularFile(prefsFile)) {
            return defaults;
        }
        Properties props = new Properties();
        try (InputStream is = Files.newInputStream(prefsFile)) {
            props.load(is);
            String p1 = PlayerProfile.sanitizeName(
                props.getProperty("player1Name"), defaults.player1Name()
            );
            String p2 = PlayerProfile.sanitizeName(
                props.getProperty("player2Name"), defaults.player2Name()
            );
            Difficulty diff = parseEnum(
                props.getProperty("difficulty"), Difficulty.class, defaults.difficulty()
            );
            int size = parseInt(props.getProperty("boardSize"), defaults.boardSize());
            int winLen = parseInt(props.getProperty("winLength"), defaults.winLength());
            int clampedSize = Math.clamp(size, GameConfig.MIN_BOARD_SIZE, GameConfig.MAX_BOARD_SIZE);
            int clampedWin = Math.clamp(winLen, GameConfig.MIN_WIN_LENGTH, clampedSize);
            boolean humanFirst = Boolean.parseBoolean(
                props.getProperty("humanPlaysFirst", Boolean.toString(defaults.humanPlaysFirst()))
            );
            boolean muted = Boolean.parseBoolean(
                props.getProperty("muted", Boolean.toString(defaults.muted()))
            );
            return new UserPreferences(
                p1, p2, diff, clampedSize, clampedWin, humanFirst, muted
            );
        } catch (IOException | RuntimeException e) {
            log.warn("Unable to read preferences from {}, using defaults: {}", prefsFile, e.getMessage());
            return defaults;
        }
    }

    public void save(UserPreferences prefs) {
        Objects.requireNonNull(prefs, "prefs");
        Properties props = new Properties();
        props.setProperty(
            "player1Name",
            PlayerProfile.sanitizeName(prefs.player1Name(), GameConfig.DEFAULT_PLAYER_1_NAME)
        );
        props.setProperty(
            "player2Name",
            PlayerProfile.sanitizeName(prefs.player2Name(), GameConfig.DEFAULT_PLAYER_2_NAME)
        );
        props.setProperty("difficulty", prefs.difficulty().name());
        props.setProperty("boardSize", Integer.toString(prefs.rules().size()));
        props.setProperty("winLength", Integer.toString(prefs.rules().winLength()));
        props.setProperty("humanPlaysFirst", Boolean.toString(prefs.humanPlaysFirst()));
        props.setProperty("muted", Boolean.toString(prefs.muted()));

        try {
            Path parent = prefsFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream os = Files.newOutputStream(prefsFile)) {
                props.store(os, "Tic-Tac-Toe User Preferences");
            }
        } catch (IOException e) {
            log.warn("Failed to save preferences to {}: {}", prefsFile, e.getMessage());
        }
    }

    private static <E extends Enum<E>> E parseEnum(String value, Class<E> type, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.trim());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
