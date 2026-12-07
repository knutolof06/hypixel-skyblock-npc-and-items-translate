package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A valve radio. The engines are stations on the dial, and the ivory keys switch items on and off. */
public final class RadioScreen extends Desk {

    private static final int DIAL_X = 100;
    private static final int DIAL_Y = 88;
    private static final int[][] NAMES = {{-38, -14}, {-32, -31}, {-14, -47}, {17, -47}, {17, -31}, {40, -14}};
    private static final int[] STRIPES = {0xFFB5412A, 0xFF3F6B8C, 0xFF5D7A3A, 0xFFC27F1E, 0xFF7A4A78, 0xFF2E2722};
    private static final int PRINT = 0xFF4B2A14;

    private float needle = angle(chatLine());
    private float speed;

    public RadioScreen(Screen parent) {
        super(parent, Design.RADIO);
        parts.add(new LanguagePart(49, 107, 102, 17));
        for (int i = 0; i < LINES.length; i++) {
            int width = i == 4 ? 60 : 36;
            parts.add(new EngineName(i, DIAL_X + NAMES[i][0] - width / 2, DIAL_Y + NAMES[i][1] - 2, width, 12));
        }
        for (int i = 0; i < LINES.length; i++) {
            int[] mark = onDial(angle(i), 66);
            parts.add(new ChatPick(i, mark[0] - 9, mark[1] - 9, 19, 19));
        }
        for (int i = 0; i < LINES.length; i++) parts.add(new ItemPick(i, 22 + i * 26, 170, 26, 25));
        parts.add(new PowerPart(22, 201, 76, 14));
        parts.add(new LookPart(104, 201, 76, 14));
        for (int g = 0; g < 4; g++) {
            for (int i = 0; i < 4; i++) addRow(plateX(g) + 4, plateY(g) + 20 + i * 17, 90, 15, g, i);
        }
    }

    private static int plateX(int group) {
        return 191 + 101 * (group % 2);
    }

    private static int plateY(int group) {
        return 17 + 100 * (group / 2);
    }

    /** Degrees, clockwise from three o'clock. */
    private static float angle(int line) {
        return 192 + 31.2f * line;
    }

    private static int[] onDial(double degrees, double radius) {
        double turn = Math.toRadians(degrees);
        return new int[]{(int) Math.round(DIAL_X + Math.cos(turn) * radius), (int) Math.round(DIAL_Y + Math.sin(turn) * radius)};
    }

    @Override
    int[] chatSpot(int line) {
        return onDial(angle(line), 58);
    }

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        canvas.picture(look.board(), 0, 0, 0, 0, WIDTH, HEIGHT, 512, 256);
        drawNeedle(canvas, seconds);
        for (int i = 0; i < LINES.length; i++) {
            int[] mark = onDial(angle(i), 66);
            for (int row = -2; row <= 2; row++) {
                int half = 2 - Math.abs(row);
                canvas.fill(mark[0] - half, mark[1] + row, half * 2 + 1, 1, STRIPES[i]);
            }
            boolean pressed = held instanceof EngineName name && name.line == i;
            int ink = pressed || state(i) == State.FAULT ? look.accent() : state(i) == State.NO_KEY ? 0xFFA67C3E : PRINT;
            Part.center(canvas, font, shortName(i), DIAL_X + NAMES[i][0], DIAL_Y + NAMES[i][1], 60, ink);
        }
        Part.center(canvas, font, language(), 100, 112, 94, PRINT);
        if (!ModConfig.INSTANCE.enabled) darken(canvas);
        for (int i = 0; i < LINES.length; i++) drawKey(canvas, font, i);

        sprite(canvas, 22, 201, ModConfig.INSTANCE.enabled ? 92 : 64, 16, 26, 14);
        Part.write(canvas, font, power(), 53, 204, 46, 0xFFF3E6C8, false);
        Part.center(canvas, font, lookLabel(), 142, 204, 70, 0xFF4B3410);

        for (int g = 0; g < 4; g++) {
            Part.write(canvas, font, Setting.board(Setting.GROUPS[g]), plateX(g) + 6, plateY(g) + 5, 84, 0xFF8E3A1D, false);
        }
        for (Row row : rows) drawRow(canvas, font, row);
    }

    /** The pointer is on a spring: it swings past the station and settles. */
    private void drawNeedle(Canvas canvas, float seconds) {
        if (carrying) {
            double turn = Math.toDegrees(Math.atan2(handY - DIAL_Y, handX - DIAL_X));
            needle = (float) Math.clamp(turn < 90 ? turn + 360 : turn, 180, 360);
            speed = 0;
        } else {
            for (float left = seconds; left > 0; left -= 1 / 240f) {
                speed += ((angle(chatLine()) - needle) * 130 - speed * 13) * Math.min(left, 1 / 240f);
                needle += speed * Math.min(left, 1 / 240f);
            }
        }
        for (int half = -28; half <= 124; half++) {
            int[] at = onDial(needle, half / 2.0);
            canvas.fill(at[0] + 1, at[1] + 2, 1, 1, 0x30000000);
        }
        for (int half = -28; half <= 124; half++) {
            int[] at = onDial(needle, half / 2.0);
            canvas.fill(at[0], at[1], 1, 1, 0xFFA3261A);
        }
        sprite(canvas, DIAL_X - 5, DIAL_Y - 5, 64, 40, 11, 11);
    }

    /** The bulb behind the glass is out. */
    private static void darken(Canvas canvas) {
        for (int y = -72; y <= 72; y++) {
            int half = (int) Math.sqrt(72.5 * 72.5 - y * y);
            canvas.fill(DIAL_X - half, DIAL_Y + y, half * 2 + 1, 1, 0x8C1E0F06);
        }
    }

    private void drawKey(Canvas canvas, Font font, int line) {
        int x = 22 + line * 26;
        int sunk = itemOn(line) ? 4 : 0;
        sprite(canvas, x, 170, sunk > 0 ? 32 : 0, 16, 26, 25);
        canvas.fill(x + 9, 173 + sunk, 8, 2, STRIPES[line]);
        Component key = itemKey(line);
        Part.center(canvas, font, key.getString().isEmpty() ? Component.literal("-") : key, x + 13, 179 + (sunk > 0 ? 3 : 0), 20, PRINT);
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        int x = row.x + 1;
        int y = row.y + 1;
        switch (row.setting) {
            case Setting.Toggle toggle -> sprite(canvas, x, y, toggle.on() ? 16 : 0, 0, 14, 11);
            case Setting.Dial dial -> {
                sprite(canvas, x, y - 1, 64, 0, 13, 13);
                pointer(canvas, x + 6, y + 5, dial, 0xFFF3E6C8);
            }
            default -> sprite(canvas, x, y, row == held ? 48 : 32, 0, 13, 11);
        }
        writeRow(canvas, font, row.setting, x + 18, y + 2, 69, PRINT, 0xFF8E3A1D, false);
    }
}
