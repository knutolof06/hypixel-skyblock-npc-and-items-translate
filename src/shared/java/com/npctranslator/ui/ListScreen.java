package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Everything on one dark page, no tabs: engines on the left, all sixteen settings in one list. */
public final class ListScreen extends EasyDesk {

    private static final int TEXT = 0xFFE4E2DC;
    private static final int DIM = 0xFF94928B;
    private static final int FIELD = 0xFF292B2F;
    private static final int FIELD_LIT = 0xFF3A3D43;
    private static final int ON = 0xFF6FB65C;
    private static final int WARNING = 0xFFE0A33A;
    private static final int FAULT = 0xFFEF6A58;
    private static final int[] GROUP_COLORS = {0xFF4F86C6, 0xFFC98B3C, 0xFF6FA35C, 0xFF9A6FC0};

    private static final int LIST_X = 138;
    private static final int LIST_WIDTH = 258;
    private static final int VALUE_X = 308;
    private static final int VALUE_WIDTH = 84;
    private static final int SIGN_WIDTH = 11;

    private final Part language = new LanguagePart(8, 130, 122, 26);
    private final Part change = new LookPart(8, 160, 122, 16);
    private final Part power = new PowerPart(8, 195, 122, 28);

    public ListScreen(Screen parent) {
        super(parent, Design.LIST);
        for (int i = 0; i < LINES.length; i++) {
            int y = engineY(i);
            parts.add(new ChatPick(i, 8, y, 75, 14));
            parts.add(new ItemPick(i, 84, y, 22, 14));
            parts.add(new EngineName(i, 107, y, 23, 14));
        }
        parts.add(language);
        parts.add(change);
        parts.add(power);
        for (int g = 0; g < 4; g++) {
            for (int i = 0; i < 4; i++) addRow(LIST_X, groupY(g) + i * 13, LIST_WIDTH, 13, g, i);
        }
    }

    private static int engineY(int line) {
        return 36 + line * 15;
    }

    private static int groupY(int group) {
        return 7 + group * 55;
    }

    // ---- drawing ------------------------------------------------------------------------

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        canvas.fill(0, 0, WIDTH, HEIGHT, 0xFF000000);
        canvas.fill(1, 1, WIDTH - 2, HEIGHT - 2, 0xFF43464B);
        canvas.fill(2, 2, WIDTH - 4, HEIGHT - 4, 0xFF1D1E21);

        canvas.text(title, 8, 9, TEXT, false);
        Component item = Setting.board("item");
        int itemWidth = Math.min(54, Part.widthOf(font, item));
        Part.write(canvas, font, Setting.board("chat"), 8, 25, 94 - itemWidth, DIM, false);
        Part.write(canvas, font, item, 106 - itemWidth, 25, 54, DIM, false);
        for (Part part : parts) {
            if (part instanceof ChatPick pick) drawChat(canvas, font, pick);
            else if (part instanceof ItemPick pick) drawItem(canvas, pick);
            else if (part instanceof EngineName name) drawMore(canvas, font, name);
        }

        field(canvas, language);
        Part.center(canvas, font, Setting.board("target"), 69, 134, 116, DIM);
        Part.center(canvas, font, language(), 69, 145, 116, TEXT);
        field(canvas, change);
        Part.center(canvas, font, lookLabel(), 69, 164, 116, TEXT);
        Part.write(canvas, font, Setting.option("enabled"), 8, 184, 122, DIM, false);
        canvas.fill(power.x, power.y, power.width, power.height, lit(power) ? 0xFFFFFFFF : 0xFF000000);
        canvas.fill(power.x + 1, power.y + 1, power.width - 2, power.height - 2, ModConfig.INSTANCE.enabled ? GREEN : RED);
        Part.center(canvas, font, power(), 69, 205, 116, 0xFFFFFFFF);

        for (int g = 0; g < 4; g++) canvas.fill(LIST_X, groupY(g), 2, 51, GROUP_COLORS[g]);
        for (Row row : rows) drawRow(canvas, font, row);
    }

    private void field(Canvas canvas, Part part) {
        canvas.fill(part.x, part.y, part.width, part.height, lit(part) ? FIELD_LIT : FIELD);
    }

    /** A round mark in front of the name, filled for the one engine that translates chat. */
    private void drawChat(Canvas canvas, Font font, ChatPick pick) {
        boolean chosen = pick.line == chatLine();
        int x = pick.x + 4;
        int y = pick.y + 3;
        field(canvas, pick);
        int ring = chosen ? ON : DIM;
        canvas.fill(x + 2, y, 4, 1, ring);
        canvas.fill(x + 2, y + 7, 4, 1, ring);
        canvas.fill(x, y + 2, 1, 4, ring);
        canvas.fill(x + 7, y + 2, 1, 4, ring);
        for (int corner = 0; corner < 4; corner++) canvas.fill(x + 1 + corner % 2 * 5, y + 1 + corner / 2 * 5, 1, 1, ring);
        if (chosen) canvas.fill(x + 2, y + 2, 4, 4, ON);
        Part.write(canvas, font, shortName(pick.line), x + 11, y, 61, state(pick.line) == State.NO_KEY ? DIM : TEXT, false);
    }

    private void drawItem(Canvas canvas, ItemPick pick) {
        boolean on = itemOn(pick.line);
        int x = pick.x + 7;
        int y = pick.y + 3;
        field(canvas, pick);
        canvas.fill(x, y, 8, 8, on ? ON : DIM);
        canvas.fill(x + 1, y + 1, 6, 6, on ? ON : FIELD);
        if (!on) return;
        for (int i = 0; i < 2; i++) canvas.fill(x + 1 + i, y + 3 + i, 1, 2, 0xFF1D1E21);
        for (int i = 0; i < 4; i++) canvas.fill(x + 3 + i, y + 5 - i, 1, 2, 0xFF1D1E21);
    }

    /** Opens the engine's card. Yellow while the engine still needs a key. */
    private void drawMore(Canvas canvas, Font font, EngineName name) {
        field(canvas, name);
        int color = switch (state(name.line)) {
            case NO_KEY -> WARNING;
            case READY -> TEXT;
            case FAULT -> FAULT;
        };
        Part.center(canvas, font, CommonComponents.ELLIPSIS, name.x + 12, name.y + 2, 20, color);
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        int y = row.y + 2;
        canvas.fill(row.x + 3, row.y, row.width - 3, 12, lit(row) ? FIELD_LIT : FIELD);
        int right = VALUE_X + VALUE_WIDTH;
        int valueWidth = VALUE_WIDTH;
        switch (row.setting) {
            case Setting.Toggle toggle -> {
                int word = Math.min(VALUE_WIDTH - 24, Part.widthOf(font, toggle.value()));
                valueWidth = word + 24;
                Part.write(canvas, font, toggle.value(), right - 24 - word, y, VALUE_WIDTH - 24, toggle.on() ? ON : DIM, false);
                canvas.fill(right - 20, y, 20, 8, toggle.on() ? ON : 0xFF5A5D63);
                canvas.fill(toggle.on() ? right - 9 : right - 19, y + 1, 8, 6, 0xFFF2F0EA);
            }
            case Setting.Dial dial -> {
                canvas.text(LEFT, VALUE_X + 3, y, litSign(row, -1) ? 0xFFFFFFFF : DIM, false);
                canvas.text(RIGHT, right - 8, y, litSign(row, 1) ? 0xFFFFFFFF : DIM, false);
                Part.center(canvas, font, dial.value(), VALUE_X + VALUE_WIDTH / 2, y, VALUE_WIDTH - SIGN_WIDTH * 2, TEXT);
            }
            default -> {
                Component value = row.setting.value().getString().isEmpty() ? CommonComponents.ELLIPSIS : row.setting.value();
                valueWidth = Part.widthOf(font, value);
                canvas.text(value, right - valueWidth, y, TEXT, false);
            }
        }
        Part.write(canvas, font, row.setting.title(), row.x + 8, y, right - valueWidth - row.x - 11, TEXT, false);
    }

    @Override
    int signUnderHand(Row row) {
        if (handX >= VALUE_X && handX < VALUE_X + SIGN_WIDTH) return -1;
        return handX >= VALUE_X + VALUE_WIDTH - SIGN_WIDTH && handX < row.x + row.width ? 1 : 0;
    }
}
