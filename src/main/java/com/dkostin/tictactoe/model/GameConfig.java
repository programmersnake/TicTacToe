package com.dkostin.tictactoe.model;

/**
 * Central application constants and rule boundaries for Tic-Tac-Toe.
 */
public final class GameConfig {

    private GameConfig() {}

    // --- Window & Viewport ---
    public static final String WINDOW_TITLE = "Tic-Tac-Toe";
    public static final int GAME_WINDOW_WIDTH = 760;
    public static final int GAME_WINDOW_HEIGHT = 620;
    public static final int BOARD_VIEWPORT_SIZE = 456;

    // --- Board Rules ---
    public static final int MIN_BOARD_SIZE = 3;
    public static final int MAX_BOARD_SIZE = 7;
    public static final int MIN_WIN_LENGTH = 3;

    // --- Player Constraints ---
    public static final int MAX_PLAYER_NAME_LENGTH = 20;
    public static final String DEFAULT_PLAYER_1_NAME = "Player 1";
    public static final String DEFAULT_PLAYER_2_NAME = "Player 2";
    public static final String DEFAULT_AI_NAME = "Minimax AI";
}
