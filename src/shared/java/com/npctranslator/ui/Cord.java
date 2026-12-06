package com.npctranslator.ui;

/** A patch cord: a chain of points under gravity, pinned at the desk and at the plug. */
public final class Cord {

    private static final int POINTS = 16;
    private static final float STEP = 1 / 60f;
    private static final float GRAVITY = 900;
    private static final float DRAG = 0.955f;

    private final float[] x = new float[POINTS];
    private final float[] y = new float[POINTS];
    private final float[] oldX = new float[POINTS];
    private final float[] oldY = new float[POINTS];
    private final float slack;
    private float spare;

    public Cord(float slack) {
        this.slack = slack;
    }

    public void place(float startX, float startY, float endX, float endY) {
        for (int i = 0; i < POINTS; i++) {
            float t = i / (POINTS - 1f);
            x[i] = oldX[i] = startX + (endX - startX) * t;
            y[i] = oldY[i] = startY + (endY - startY) * t;
        }
        for (int i = 0; i < 90; i++) step(startX, startY, endX, endY);
    }

    public void move(float startX, float startY, float endX, float endY, float seconds) {
        spare = Math.min(spare + seconds, 0.1f);
        for (; spare >= STEP; spare -= STEP) step(startX, startY, endX, endY);
        pin(startX, startY, endX, endY);
    }

    private void step(float startX, float startY, float endX, float endY) {
        for (int i = 1; i < POINTS - 1; i++) {
            float vx = (x[i] - oldX[i]) * DRAG;
            float vy = (y[i] - oldY[i]) * DRAG;
            oldX[i] = x[i];
            oldY[i] = y[i];
            x[i] += vx;
            y[i] += vy + GRAVITY * STEP * STEP;
        }
        // The cord runs under the desk on a weight, so there is always just enough of it.
        float link = ((float) Math.hypot(endX - startX, endY - startY) + slack) / (POINTS - 1);
        for (int pass = 0; pass < 24; pass++) {
            pin(startX, startY, endX, endY);
            for (int i = 1; i < POINTS; i++) {
                float dx = x[i] - x[i - 1];
                float dy = y[i] - y[i - 1];
                float length = Math.max(0.001f, (float) Math.hypot(dx, dy));
                float pull = (length - link) / length / 2;
                x[i - 1] += dx * pull;
                y[i - 1] += dy * pull;
                x[i] -= dx * pull;
                y[i] -= dy * pull;
            }
        }
        pin(startX, startY, endX, endY);
    }

    private void pin(float startX, float startY, float endX, float endY) {
        x[0] = startX;
        y[0] = startY;
        x[POINTS - 1] = endX;
        y[POINTS - 1] = endY;
    }

    public float lowest() {
        float lowest = y[0];
        for (float value : y) lowest = Math.max(lowest, value);
        return lowest;
    }

    public void draw(Canvas canvas, int body, int light, int dark) {
        trace(canvas, 1, 2, 3, 0x48000000);
        trace(canvas, -1, -1, 3, dark);
        trace(canvas, -1, -1, 2, body);
        trace(canvas, -1, -1, 1, light);
    }

    /** Walks the cord one pixel at a time and stamps a square brush, without smoothing. */
    private void trace(Canvas canvas, int dx, int dy, int size, int color) {
        int lastX = Integer.MIN_VALUE;
        int lastY = Integer.MIN_VALUE;
        for (int i = 1; i < POINTS; i++) {
            int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(x[i] - x[i - 1]), Math.abs(y[i] - y[i - 1]))));
            for (int s = 0; s < steps; s++) {
                int px = Math.round(x[i - 1] + (x[i] - x[i - 1]) * s / steps) + dx;
                int py = Math.round(y[i - 1] + (y[i] - y[i - 1]) * s / steps) + dy;
                if (px == lastX && py == lastY) continue;
                stamp(canvas, px, py, size, color, lastX, lastY);
                lastX = px;
                lastY = py;
            }
        }
    }

    /** Paints only what the previous stamp did not cover, so see-through colours stay even. */
    private static void stamp(Canvas canvas, int px, int py, int size, int color, int lastX, int lastY) {
        int moveX = px - lastX;
        int moveY = py - lastY;
        if (Math.abs((long) px - lastX) > 1 || Math.abs((long) py - lastY) > 1) {
            canvas.fill(px, py, size, size, color);
            return;
        }
        if (moveX != 0) canvas.fill(moveX > 0 ? px + size - 1 : px, py, 1, size, color);
        if (moveY != 0) {
            int from = moveX < 0 ? px + 1 : px;
            canvas.fill(from, moveY > 0 ? py + size - 1 : py, moveX == 0 ? size : size - 1, 1, color);
        }
    }
}
