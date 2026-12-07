package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A kilim on the loom. Five engines are five balls of wool; the shuttle lies under the one that
 * translates chat, and a diamond is woven for each engine that may translate items.
 */
public final class LoomScreen extends Desk {

    private static final int[] WOOL = {0xFF9C3328, 0xFF3B6A94, 0xFF55703F, 0xFFCF9A3A, 0xFF7D4468, 0xFF3F8A80};
    private static final int[] MIDDLES = {75, 129, 183, 237, 299, 361};
    private static final int[] BARE = {0xFF561C16, 0xFF182439, 0xFF29351F, 0xFF3B1C2C};
    private static final int CREAM = 0xFFF3EAD0;
    private static final int SHUTTLE_Y = 94;

    private float shuttle = middle(chatLine());

    public LoomScreen(Screen parent) {
        super(parent, Design.LOOM);
        parts.add(new LanguagePart(118, 1, 168, 12));
        parts.add(new LookPart(306, 1, 84, 12));
        parts.add(new PowerPart(20, 32, 25, 25));
        for (int i = 0; i < LINES.length; i++) parts.add(new EngineName(i, middle(i) - (i == 4 ? 32 : 23), 48, i == 4 ? 64 : 46, 14));
        for (int i = 0; i < LINES.length; i++) parts.add(new ItemPick(i, middle(i) - 22, 66, 44, 20));
        for (int i = 0; i < LINES.length; i++) parts.add(new ChatPick(i, middle(i) - 26, 87, 52, 15));
        for (int g = 0; g < 4; g++) {
            for (int i = 0; i < 4; i++) addRow(83 + i * 77, 110 + g * 27, 75, 18, g, i);
        }
    }

    private static int middle(int line) {
        return MIDDLES[line];
    }

    @Override
    int[] chatSpot(int line) {
        return new int[]{middle(line), SHUTTLE_Y};
    }

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        canvas.picture(look.board(), 0, 0, 0, 0, WIDTH, HEIGHT, 512, 256);
        Part.center(canvas, font, language(), 202, 3, 162, CREAM);
        Part.center(canvas, font, lookLabel(), 348, 3, 80, CREAM);
        sprite(canvas, 22, 34, ModConfig.INSTANCE.enabled ? 64 : 86, 42, 21, 21);
        for (int i = 0; i < LINES.length; i++) drawEngine(canvas, font, i);
        drawShuttle(canvas, seconds);
        for (int g = 0; g < 4; g++) {
            Part.write(canvas, font, Setting.board(Setting.GROUPS[g]), 19, 115 + g * 27, 56, CREAM, true);
        }
        for (Row row : rows) drawRow(canvas, font, row);
    }

    private void drawEngine(Canvas canvas, Font font, int line) {
        int x = middle(line);
        // The sheet has room for five in a row.
        sprite(canvas, x - 12, 19, line % 5 * 25, line / 5 * 74, 25, 25);
        boolean pressed = held instanceof EngineName name && name.line == line;
        int ink = pressed || state(line) == State.FAULT ? look.accent() : state(line) == State.NO_KEY ? 0xFF9A8662 : look.ink();
        Part.center(canvas, font, shortName(line), x, 51 + line % 2, line == 4 ? 62 : 44, ink);

        Component key = itemKey(line);
        int room = Math.min(Part.widthOf(font, key), 22);
        int diamondX = room == 0 ? x - 11 : x - 18;
        if (itemOn(line)) sprite(canvas, diamondX, 69, line < 5 ? line * 24 : 26, line < 5 ? 26 : 74, 23, 15);
        else sprite(canvas, diamondX, 69, 0, 42, 23, 15);
        if (room == 0) return;
        Paper.strip(canvas, x + 8, 71 + line % 2, room + 5, 11, line * 13 + 2, 1, 0.2f);
        Part.write(canvas, font, key, x + 11, 73 + line % 2, room, look.ink(), false);
    }

    /** The thread it leaves behind is the start of the next row. */
    private void drawShuttle(Canvas canvas, float seconds) {
        shuttle = carrying ? (float) Math.clamp(handX, 34, 370) : glide(shuttle, middle(chatLine()), 9, seconds);
        int x = Math.round(shuttle);
        int wool = WOOL[chatLine()];
        for (int i = 14; i < x; i += 2) {
            canvas.fill(i, 100 + i / 2 % 2, 2, 1, wool);
            canvas.fill(i, 101 - i / 2 % 2, 2, 1, Paper.darker(wool));
        }
        sprite(canvas, x - 18, SHUTTLE_Y - 4, 24, 42, 36, 9);
        canvas.fill(x - 8, SHUTTLE_Y - 2, 16, 5, wool);
        for (int i = -6; i < 8; i += 3) canvas.fill(x + i, SHUTTLE_Y - 2, 1, 5, Paper.darker(wool));
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        int x = row.x + 1;
        int y = row.y + (row.group < 3 ? 4 : 3);
        switch (row.setting) {
            case Setting.Toggle toggle -> sprite(canvas, x, y, toggle.on() ? 14 : 0, 60, 13, 11);
            case Setting.Dial dial -> {
                long woven = Math.round(dial.turned() * 24);
                for (int bar = 0; bar < 4; bar++) {
                    int height = 3 + bar * 2;
                    canvas.fill(x + bar * 3, y + 10 - height, 2, height, BARE[row.group]);
                    // 24 stitches in all: 3, 5, 7 and 9.
                    int done = (int) Math.clamp(woven - bar * (bar + 2), 0, height);
                    canvas.fill(x + bar * 3, y + 10 - done, 2, done, 0xFFEADFC4);
                }
            }
            default -> sprite(canvas, x, y, row == held ? 42 : 28, 60, 13, 11);
        }
        Part.write(canvas, font, row.setting.label(), x + 16, y + 2, 58, CREAM, true);
    }
}
