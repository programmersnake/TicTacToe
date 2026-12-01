package com.dkostin.tictactoe.util;

import com.dkostin.tictactoe.model.GameConfig;
import com.dkostin.tictactoe.render.IconFactory;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeType;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Centralized single-Stage scene manager operating on a fixed {@code 760x620} logical
 * coordinate system with uniform aspect-ratio scaling and {@code F11} Fullscreen toggle.
 */
@Slf4j
public final class SceneManager {

    private static final String ACTIVE_CONTROLLER_KEY = "tictactoe.activeController";
    private static final String VIEWPORT_WRAPPER_KEY = "tictactoe.viewportWrapper";
    private static final String STYLESHEET_PATH = "/styles/tictactoe.css";

    private SceneManager() {}

    public static void initializePrimaryStage(Stage primaryStage, String initialFxml) throws IOException {
        Objects.requireNonNull(primaryStage, "primaryStage");
        primaryStage.setTitle(GameConfig.WINDOW_TITLE);
        try {
            primaryStage.getIcons().setAll(IconFactory.createAppIcon(64));
        } catch (Exception ignored) {
            // Headless or platform icon restriction
        }

        primaryStage.setResizable(true);
        primaryStage.setFullScreenExitHint("Press F11 to exit Fullscreen");
        primaryStage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        primaryStage.setOnCloseRequest(event -> disposeActiveController(primaryStage));

        StackPane viewportWrapper = new StackPane();
        viewportWrapper.setAlignment(Pos.CENTER);
        viewportWrapper.setStyle("-fx-background-color: #F1F5F9;");

        Scene scene = new Scene(
            viewportWrapper,
            GameConfig.GAME_WINDOW_WIDTH,
            GameConfig.GAME_WINDOW_HEIGHT
        );
        URL cssUrl = SceneManager.class.getResource(STYLESHEET_PATH);
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.F11) {
                toggleFullScreen(primaryStage);
                event.consume();
            }
        });

        ChangeListener<Number> resizeListener = (obs, oldVal, newVal) ->
            updateViewportScale(viewportWrapper, scene.getWidth(), scene.getHeight());
        scene.widthProperty().addListener(resizeListener);
        scene.heightProperty().addListener(resizeListener);

        primaryStage.fullScreenProperty().addListener((obs, wasFull, isFull) ->
            Platform.runLater(() -> {
                if (!isFull) {
                    viewportWrapper.setPrefSize(
                        GameConfig.GAME_WINDOW_WIDTH, GameConfig.GAME_WINDOW_HEIGHT
                    );
                    primaryStage.sizeToScene();
                }
                updateViewportScale(viewportWrapper, scene.getWidth(), scene.getHeight());
            })
        );

        primaryStage.getProperties().put(VIEWPORT_WRAPPER_KEY, viewportWrapper);
        primaryStage.setScene(scene);

        loadIntoStage(primaryStage, initialFxml, null);
        primaryStage.sizeToScene();
        primaryStage.setMinWidth(GameConfig.GAME_WINDOW_WIDTH);
        primaryStage.setMinHeight(GameConfig.GAME_WINDOW_HEIGHT);
        primaryStage.show();
    }

    public static void toggleFullScreen(Stage stage) {
        if (stage != null) {
            stage.setFullScreen(!stage.isFullScreen());
        }
    }

    public static void switchScene(Stage stage, String fxmlPath) {
        switchScene(stage, fxmlPath, null);
    }

    public static <T> void switchScene(
            Stage stage, String fxmlPath, Consumer<T> controllerConfigurer) {
        try {
            loadIntoStage(stage, fxmlPath, controllerConfigurer);
        } catch (IOException e) {
            log.error("Failed to switch scene to: {}", fxmlPath, e);
        }
    }

    private static <T> void loadIntoStage(
            Stage stage, String fxmlPath, Consumer<T> controllerConfigurer) throws IOException {
        disposeActiveController(stage);

        String normalized = fxmlPath.startsWith("/") ? fxmlPath : "/" + fxmlPath;
        URL resource = SceneManager.class.getResource(normalized);
        if (resource == null) {
            throw new IOException("FXML resource not found: " + normalized);
        }

        FXMLLoader loader = new FXMLLoader(resource);
        Parent contentRoot = loader.load();
        T controller = loader.getController();

        Parent framedRoot = wrapWithCabinetFrame(contentRoot);

        if (controllerConfigurer != null && controller != null) {
            controllerConfigurer.accept(controller);
        }

        stage.getProperties().put(ACTIVE_CONTROLLER_KEY, controller);

        Object wrapperObj = stage.getProperties().get(VIEWPORT_WRAPPER_KEY);
        if (wrapperObj instanceof StackPane wrapper) {
            wrapper.getChildren().setAll(framedRoot);
            Scene scene = stage.getScene();
            if (scene != null) {
                updateViewportScale(wrapper, scene.getWidth(), scene.getHeight());
            }
        } else {
            Scene scene = new Scene(
                framedRoot, GameConfig.GAME_WINDOW_WIDTH, GameConfig.GAME_WINDOW_HEIGHT
            );
            URL cssUrl = SceneManager.class.getResource(STYLESHEET_PATH);
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }
            stage.setScene(scene);
        }

        contentRoot.requestFocus();
    }

    private static Parent wrapWithCabinetFrame(Parent contentRoot) {
        double w = GameConfig.GAME_WINDOW_WIDTH;
        double h = GameConfig.GAME_WINDOW_HEIGHT;
        if (contentRoot instanceof Region region) {
            region.setMinSize(w, h);
            region.setPrefSize(w, h);
            region.setMaxSize(w, h);
        }
        contentRoot.setClip(new Rectangle(w, h));

        Rectangle borderOverlay = new Rectangle(w, h);
        borderOverlay.setFill(Color.TRANSPARENT);
        borderOverlay.setStroke(Color.web("#CBD5E1"));
        borderOverlay.setStrokeWidth(1.5);
        borderOverlay.setStrokeType(StrokeType.INSIDE);
        borderOverlay.setMouseTransparent(true);

        StackPane frame = new StackPane(contentRoot, borderOverlay);
        frame.setAlignment(Pos.TOP_LEFT);
        frame.setMinSize(w, h);
        frame.setPrefSize(w, h);
        frame.setMaxSize(w, h);
        return frame;
    }

    private static void updateViewportScale(StackPane wrapper, double sceneWidth, double sceneHeight) {
        if (wrapper.getChildren().isEmpty() || sceneWidth <= 0 || sceneHeight <= 0) {
            return;
        }
        Parent content = (Parent) wrapper.getChildren().get(0);
        double scaleX = sceneWidth / GameConfig.GAME_WINDOW_WIDTH;
        double scaleY = sceneHeight / GameConfig.GAME_WINDOW_HEIGHT;
        double uniformScale = Math.min(scaleX, scaleY);
        content.setScaleX(uniformScale);
        content.setScaleY(uniformScale);
    }

    private static void disposeActiveController(Stage stage) {
        if (stage == null) {
            return;
        }
        Object previous = stage.getProperties().remove(ACTIVE_CONTROLLER_KEY);
        if (previous instanceof DisposableController disposable) {
            disposable.dispose();
        }
    }
}
