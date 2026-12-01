package com.dkostin.tictactoe.render;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

/**
 * Generates crisp light-palette procedural RGBA icons for the application window.
 */
public final class IconFactory {

    private IconFactory() {}

    public static Image createAppIcon(int size) {
        WritableImage image = new WritableImage(size, size);
        PixelWriter pw = image.getPixelWriter();

        Color bg = Color.web("#FFFFFF");
        Color border = Color.web("#CBD5E1");
        Color grid = Color.web("#E2E8F0");
        Color cobalt = Color.web("#2563EB");
        Color rose = Color.web("#E11D48");

        int cornerRadius = Math.max(4, size / 6);
        int third = size / 3;
        int lineThickness = Math.max(1, size / 24);

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (!insideRoundedRect(x, y, size, size, cornerRadius)) {
                    pw.setColor(x, y, Color.TRANSPARENT);
                    continue;
                }
                if (x < lineThickness || y < lineThickness
                        || x >= size - lineThickness || y >= size - lineThickness) {
                    pw.setColor(x, y, border);
                    continue;
                }
                boolean onGrid = (Math.abs(x - third) <= lineThickness / 2 && y > 4 && y < size - 4)
                    || (Math.abs(x - 2 * third) <= lineThickness / 2 && y > 4 && y < size - 4)
                    || (Math.abs(y - third) <= lineThickness / 2 && x > 4 && x < size - 4)
                    || (Math.abs(y - 2 * third) <= lineThickness / 2 && x > 4 && x < size - 4);
                pw.setColor(x, y, onGrid ? grid : bg);
            }
        }

        drawX(pw, size / 6.0, size / 6.0, third * 0.28, Math.max(2.0, size / 14.0), cobalt, size);
        drawO(pw, size * 0.5, size * 0.5, third * 0.30, Math.max(2.0, size / 14.0), rose, size);
        drawX(pw, size * 5.0 / 6.0, size * 5.0 / 6.0, third * 0.28, Math.max(2.0, size / 14.0), cobalt, size);

        return image;
    }

    private static boolean insideRoundedRect(int x, int y, int w, int h, int r) {
        if (x < r && y < r) {
            return distSq(x, y, r, r) <= r * r;
        }
        if (x >= w - r && y < r) {
            return distSq(x, y, w - r - 1, r) <= r * r;
        }
        if (x < r && y >= h - r) {
            return distSq(x, y, r, h - r - 1) <= r * r;
        }
        if (x >= w - r && y >= h - r) {
            return distSq(x, y, w - r - 1, h - r - 1) <= r * r;
        }
        return true;
    }

    private static double distSq(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        return dx * dx + dy * dy;
    }

    private static void drawX(
            PixelWriter pw, double cx, double cy, double halfSpan, double thickness, Color color, int size) {
        int minX = Math.max(0, (int) Math.floor(cx - halfSpan - thickness));
        int maxX = Math.min(size - 1, (int) Math.ceil(cx + halfSpan + thickness));
        int minY = Math.max(0, (int) Math.floor(cy - halfSpan - thickness));
        int maxY = Math.min(size - 1, (int) Math.ceil(cy + halfSpan + thickness));
        double halfThick = thickness * 0.65;

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                double dx = x - cx;
                double dy = y - cy;
                if (Math.abs(dx) <= halfSpan && Math.abs(dy) <= halfSpan) {
                    if (Math.abs(dx - dy) <= halfThick || Math.abs(dx + dy) <= halfThick) {
                        pw.setColor(x, y, color);
                    }
                }
            }
        }
    }

    private static void drawO(
            PixelWriter pw, double cx, double cy, double radius, double thickness, Color color, int size) {
        int minX = Math.max(0, (int) Math.floor(cx - radius - thickness));
        int maxX = Math.min(size - 1, (int) Math.ceil(cx + radius + thickness));
        int minY = Math.max(0, (int) Math.floor(cy - radius - thickness));
        int maxY = Math.min(size - 1, (int) Math.ceil(cy + radius + thickness));
        double inner = radius - thickness * 0.6;
        double outer = radius + thickness * 0.6;

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                double d = Math.hypot(x - cx, y - cy);
                if (d >= inner && d <= outer) {
                    pw.setColor(x, y, color);
                }
            }
        }
    }
}
