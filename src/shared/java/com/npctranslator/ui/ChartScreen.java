package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;

/**
 * A sea chart. The engines are islands: the ship anchors at the one that translates chat, a flag
 * flies where items may be translated, and an engine without a key is only a guess in dots.
 */
public final class ChartScreen extends Desk {

    private static final int[][] ISLANDS = {{62, 108}, {152, 52}, {236, 62}, {168, 108}, {346, 108}, {248, 116}};
    private static final int[][] BOXES = {{11, 11}, {281, 11}, {11, 149}, {281, 149}};
    /** The sea: everything inside the frame that no cartouche covers. */
    private static final int[][] SEA = {{9, 9, 386, 2}, {9, 11, 2, 70}, {123, 11, 158, 70}, {393, 11, 2, 70}, {9, 81, 386, 68},
            {9, 149, 2, 70}, {123, 149, 158, 70}, {393, 149, 2, 70}, {9, 219, 386, 2}};

    private float shipX = chatSpot(chatLine())[0];
    private float shipY = chatSpot(chatLine())[1];
    private float fromX = shipX;
    private float fromY = shipY;
    private int bound = chatLine();
    private boolean west;
    private float wake;
    private float time;

    public ChartScreen(Screen parent) {
        super(parent, Design.CHART);
        parts.add(new LanguagePart(130, 12, 144, 15));
        for (int i = 0; i < LINES.length; i++) {
            int x = ISLANDS[i][0];
            int y = ISLANDS[i][1];
            parts.add(new ItemPick(i, x + 11, y - 17, 17, 14));
            parts.add(new ChatPick(i, x - 22, y - 13, 44, 25));
            parts.add(new EngineName(i, x - 31, y + 12, 62, 12));
        }
        parts.add(new LookPart(124, 160, 68, 60));
        parts.add(new PowerPart(216, 164, 60, 56));
        for (int g = 0; g < 4; g++) {
            for (int i = 0; i < 4; i++) addRow(BOXES[g][0] + 5, BOXES[g][1] + 14 + i * 13, 102, 13, g, i);
        }
    }

    @Override
    int[] chatSpot(int line) {
        return new int[]{ISLANDS[line][0] + 34, ISLANDS[line][1] + 4};
    }

    @Override
    void sprite(Canvas canvas, int x, int y, int u, int v, int width, int height) {
        canvas.picture(look.parts(), x, y, u, v, width, height, 256, 128);
    }

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        boolean on = ModConfig.INSTANCE.enabled;
        time += seconds;
        canvas.picture(look.board(), 0, 0, 0, 0, WIDTH, HEIGHT, 512, 256);
        for (int i = 0; i < LINES.length; i++) drawIsland(canvas, font, i);
        sprite(canvas, 239, 166, on ? 80 : 96, 64, 15, 34);
        if (on && time % 3 < 1.8f) drawRays(canvas);
        sail(canvas, seconds);
        // Without power night falls.
        for (int[] water : SEA) if (!on) canvas.fill(water[0], water[1], water[2], water[3], 0x68101C30);
        Part.center(canvas, font, language(), 202, 15, 136, look.ink());
        Part.center(canvas, font, lookLabel(), 158, 210, 62, look.ink());
        Part.center(canvas, font, power(), 246, 210, 54, look.ink());

        for (int g = 0; g < 4; g++) {
            Part.write(canvas, font, Setting.board(Setting.GROUPS[g]), BOXES[g][0] + 7, BOXES[g][1] + 5, 96, look.accent(), false);
        }
        for (Row row : rows) drawRow(canvas, font, row);
    }

    private void drawIsland(Canvas canvas, Font font, int line) {
        int x = ISLANDS[line][0];
        int y = ISLANDS[line][1];
        State state = state(line);
        int dotted = state == State.NO_KEY ? 1 : 0;
        // The sheet has room for five in a row.
        if (line < 5) sprite(canvas, x - 25, y - 17, line * 50, dotted * 32, 50, 32);
        else sprite(canvas, x - 25, y - 17, 120 + dotted * 50, 64, 50, 32);
        if (itemOn(line)) sprite(canvas, x + 14, y - 14, 44, 64, 12, 10);
        else sprite(canvas, x + 14, y - 14, 57, 64, 1, 10);
        if (state == State.FAULT) sprite(canvas, x - 9, y - 24, 60, 64, 17, 11);
        boolean pressed = held instanceof EngineName name && name.line == line;
        Part.center(canvas, font, shortName(line), x, y + 14, 62, pressed ? look.accent() : look.ink());
    }

    /** Three strokes of the pen on either side of the lamp. */
    private void drawRays(Canvas canvas) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 6; i++) {
                int x = 246 + side * (7 + i);
                canvas.fill(x, 170, 1, 1, look.ink());
                if (i == 0) continue;
                canvas.fill(x, 168 - i / 2, 1, 1, look.ink());
                canvas.fill(x, 172 + i / 2, 1, 1, look.ink());
            }
        }
    }

    private void sail(Canvas canvas, float seconds) {
        int[] port = chatSpot(chatLine());
        if (carrying || bound != chatLine()) {
            bound = chatLine();
            fromX = shipX;
            fromY = shipY;
        }
        float goalX = carrying ? (float) Math.clamp(handX, 20, 384) : port[0];
        float goalY = carrying ? (float) Math.clamp(handY, 20, 210) : port[1];
        float way = (float) Math.hypot(goalX - shipX, goalY - shipY);
        if (Math.abs(goalX - shipX) > 1) west = goalX < shipX;
        if (way > 0.5f) {
            float step = Math.min(1, (carrying ? 900 : 70 + way) * seconds / way);
            shipX += (goalX - shipX) * step;
            shipY += (goalY - shipY) * step;
            wake = 1;
        } else {
            wake = Math.max(0, wake - seconds);
        }

        float sailed = (float) Math.hypot(shipX - fromX, shipY - fromY);
        for (int i = 0; i < sailed - 10; i += 5) {
            int x = Math.round(fromX + (shipX - fromX) * i / sailed);
            int y = Math.round(fromY + (shipY - fromY) * i / sailed) + 7;
            canvas.fill(x, y, 2, 1, Paper.fade(0xA5301F, wake));
        }
        int bob = Math.sin(time * 2.2) > 0.3 ? 1 : 0;
        sprite(canvas, Math.round(shipX) - 10, Math.round(shipY) - 10 + bob, west ? 22 : 0, 64, 21, 20);
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        int x = row.x + 2;
        int y = row.y + 1;
        switch (row.setting) {
            case Setting.Toggle toggle -> sprite(canvas, x, y, toggle.on() ? 14 : 0, 100, 12, 11);
            case Setting.Dial dial -> {
                // A pin on a ruler.
                sprite(canvas, x, y + 2, 56, 101, 13, 5);
                int pin = x + (int) Math.round(dial.turned() * 12);
                canvas.fill(pin, y + 2, 1, 6, look.accent());
                canvas.fill(pin - 1, y, 3, 3, look.accent());
            }
            default -> sprite(canvas, x, y, row == held ? 42 : 28, 100, 11, 11);
        }
        writeRow(canvas, font, row.setting, x + 17, y + 2, 82, look.ink(), look.accent(), false);
    }
}
