package com.npctranslator.ui;

/** Strips of paper cut by hand: no two ends are torn the same way. */
public final class Paper {

    public static final int INK = 0xFF3B3229;
    public static final int FADED_INK = 0xFF84765A;
    public static final int RED_INK = 0xFFA63326;

    private static final int LIGHT = 0xF7F0DC;
    private static final int FACE = 0xECE2C6;
    private static final int EDGE = 0xD3C49D;

    private Paper() {
    }

    public static int fade(int rgb, float alpha) {
        return (Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    /** @param age 0 is fresh, 1 is yellowed */
    public static void strip(Canvas canvas, int x, int y, int width, int height, int seed, float alpha, float age) {
        int face = fade(mix(FACE, 0xC9B98C, age), alpha);
        canvas.fill(x + 1, y + height, width - 1, 1, fade(0x000000, alpha * 0.35f));
        for (int row = 0; row < height; row++) {
            int left = tear(seed, row);
            int right = tear(seed + 31, row);
            int color = row == 0 ? fade(mix(LIGHT, 0xD8CAA0, age), alpha) : row == height - 1 ? fade(mix(EDGE, 0xA8966C, age), alpha) : face;
            canvas.fill(x + left, y + row, width - left - right, 1, color);
        }
    }

    private static int tear(int seed, int row) {
        int hash = (seed * 374761393 + row / 2 * 668265263) * 1274126177;
        return (hash >>> 28) < 5 ? 1 : 0;
    }

    private static int mix(int from, int to, float amount) {
        int r = Math.round((from >> 16 & 255) + ((to >> 16 & 255) - (from >> 16 & 255)) * amount);
        int g = Math.round((from >> 8 & 255) + ((to >> 8 & 255) - (from >> 8 & 255)) * amount);
        int b = Math.round((from & 255) + ((to & 255) - (from & 255)) * amount);
        return r << 16 | g << 8 | b;
    }
}
