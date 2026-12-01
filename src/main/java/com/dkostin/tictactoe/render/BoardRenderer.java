package com.dkostin.tictactoe.render;

import com.dkostin.tictactoe.model.CellPos;
import com.dkostin.tictactoe.model.Mark;
import com.dkostin.tictactoe.model.WinningLine;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

/**
 * Pure presentation helper creating flat, minimalist vector X/O marks and animated winning lines.
 */
public final class BoardRenderer {

    public static final Color COLOR_X = Color.web("#2563EB");
    public static final Color COLOR_O = Color.web("#E11D48");
    public static final Color COLOR_WIN = Color.web("#10B981");

    private BoardRenderer() {}

    public static Node createMarkNode(Mark mark, double cellSize, boolean ghost) {
        if (mark == null || !mark.isOccupied()) {
            return new Group();
        }
        double strokeWidth = Math.max(3.0, cellSize * 0.105);
        double padding = cellSize * 0.25;
        double radius = (cellSize / 2.0) - padding;
        double center = cellSize / 2.0;

        Group group = new Group();
        if (mark == Mark.X) {
            Line l1 = new Line(padding, padding, cellSize - padding, cellSize - padding);
            Line l2 = new Line(cellSize - padding, padding, padding, cellSize - padding);
            for (Line line : new Line[]{l1, l2}) {
                line.setStroke(COLOR_X);
                line.setStrokeWidth(strokeWidth);
                line.setStrokeLineCap(StrokeLineCap.ROUND);
            }
            group.getChildren().addAll(l1, l2);
        } else {
            Circle ring = new Circle(center, center, radius);
            ring.setFill(Color.TRANSPARENT);
            ring.setStroke(COLOR_O);
            ring.setStrokeWidth(strokeWidth);
            group.getChildren().add(ring);
        }

        if (ghost) {
            group.setOpacity(0.24);
        }
        group.setMouseTransparent(true);
        return group;
    }

    public static void playPopInAnimation(Node node) {
        node.setScaleX(0.60);
        node.setScaleY(0.60);
        ScaleTransition st = new ScaleTransition(Duration.millis(120), node);
        st.setFromX(0.60);
        st.setFromY(0.60);
        st.setToX(1.0);
        st.setToY(1.0);
        st.play();
    }

    public static void renderWinningStrikeThrough(
            Pane overlayPane,
            WinningLine winningLine,
            double gridOriginOffset,
            double cellSize,
            double cellGap,
            boolean animate) {
        overlayPane.getChildren().clear();
        if (winningLine == null) {
            return;
        }
        CellPos first = winningLine.firstCell();
        CellPos last = winningLine.lastCell();

        double x1 = gridOriginOffset + first.col() * (cellSize + cellGap) + cellSize / 2.0;
        double y1 = gridOriginOffset + first.row() * (cellSize + cellGap) + cellSize / 2.0;
        double x2 = gridOriginOffset + last.col() * (cellSize + cellGap) + cellSize / 2.0;
        double y2 = gridOriginOffset + last.row() * (cellSize + cellGap) + cellSize / 2.0;

        Line strike = new Line(x1, y1, animate ? x1 : x2, animate ? y1 : y2);
        strike.setStroke(COLOR_WIN);
        strike.setStrokeWidth(Math.max(4.0, cellSize * 0.11));
        strike.setStrokeLineCap(StrokeLineCap.ROUND);
        strike.setMouseTransparent(true);

        overlayPane.getChildren().add(strike);

        if (animate) {
            Timeline tl = new Timeline(
                new KeyFrame(Duration.ZERO,
                    new KeyValue(strike.endXProperty(), x1),
                    new KeyValue(strike.endYProperty(), y1)),
                new KeyFrame(Duration.millis(200),
                    new KeyValue(strike.endXProperty(), x2),
                    new KeyValue(strike.endYProperty(), y2))
            );
            tl.play();
        }
    }
}
