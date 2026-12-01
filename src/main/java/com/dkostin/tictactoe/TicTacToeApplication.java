package com.dkostin.tictactoe;

import com.dkostin.tictactoe.util.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Single JavaFX Application entry point for Tic-Tac-Toe.
 */
public class TicTacToeApplication extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        SceneManager.initializePrimaryStage(primaryStage, "MainMenu.fxml");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
