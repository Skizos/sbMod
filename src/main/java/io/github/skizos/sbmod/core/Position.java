package io.github.skizos.sbmod.core;

import com.google.gson.annotations.Expose;

/**
 * Overlay position in GUI-scaled pixels. Negative values anchor to the right/bottom edge,
 * so overlays stay in their corner when the window is resized.
 */
public class Position {
    @Expose public int x;
    @Expose public int y;
    @Expose public float scale = 1f;

    private final transient int defaultX;
    private final transient int defaultY;

    public Position(int x, int y) {
        this.x = this.defaultX = x;
        this.y = this.defaultY = y;
    }

    @SuppressWarnings("unused") // for Gson
    private Position() {
        this(10, 10);
    }

    public int absX(int screenWidth, int width) {
        int w = Math.round(width * scale);
        int ax = x < 0 ? screenWidth + x - w : x;
        return clamp(ax, 0, Math.max(0, screenWidth - w));
    }

    public int absY(int screenHeight, int height) {
        int h = Math.round(height * scale);
        int ay = y < 0 ? screenHeight + y - h : y;
        return clamp(ay, 0, Math.max(0, screenHeight - h));
    }

    /** Store an absolute top-left position, anchored to whichever screen half it is in. */
    public void setAbs(int screenWidth, int screenHeight, int absX, int absY, int width, int height) {
        int w = Math.round(width * scale);
        int h = Math.round(height * scale);
        absX = clamp(absX, 0, Math.max(0, screenWidth - w));
        absY = clamp(absY, 0, Math.max(0, screenHeight - h));
        int right = screenWidth - absX - w;
        int bottom = screenHeight - absY - h;
        x = absX + w / 2 > screenWidth / 2 && right > 0 ? -right : absX;
        y = absY + h / 2 > screenHeight / 2 && bottom > 0 ? -bottom : absY;
    }

    public void reset() {
        x = defaultX;
        y = defaultY;
        scale = 1f;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
