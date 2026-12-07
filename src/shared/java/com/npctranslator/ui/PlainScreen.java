package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.config.ModConfig.TranslationProvider;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The board for people who just want to change a setting: tabs, full names, the explanation right
 * under each of them and buttons like the game's own.
 */
public final class PlainScreen extends EasyDesk {

    private static final String[] TABS = {"engines", "chat", "item", "voice", "bubble"};
    private static final int TEXT = 0xFF2E2E2E;
    private static final int SMALL_TEXT = 0xFF5A5A5A;
    private static final int GREY = 0xFF6F6F6F;

    private static final int PAGE_X = 112;
    private static final int ROW_STEP = 49;
    private static final int BUTTON_X = 296;
    private static final int BUTTON_WIDTH = 94;
    private static final int STEP_WIDTH = 14;
    private static final int NOTE_WIDTH = 172;
    private static final int NOTE_LINES = 3;

    private final List<Part> side = new ArrayList<>();
    private int open;

    public PlainScreen(Screen parent) {
        super(parent, Design.PLAIN);
        for (int i = 0; i < TABS.length; i++) side.add(new Tab(i));
        side.add(new LanguagePart(9, 136, 96, 28));
        side.add(new LookPart(9, 168, 96, 18));
        side.add(new PowerPart(9, 203, 96, 18));
        turnTo(0);
    }

    private void turnTo(int page) {
        open = page;
        rows.clear();
        parts.clear();
        parts.addAll(side);
        for (int i = 0; page == 0 && i < LINES.length; i++) {
            int y = engineY(i) + 7;
            parts.add(new ChatPick(i, 206, y, 48, 18));
            parts.add(new ItemPick(i, 257, y, 56, 18));
            parts.add(new EngineName(i, 316, y, 74, 18));
        }
        for (int i = 0; page > 0 && i < 4; i++) addRow(PAGE_X, 18 + i * ROW_STEP, 282, ROW_STEP - 4, page - 1, i);
    }

    private static int engineY(int line) {
        return 18 + line * 40;
    }

    // ---- drawing ------------------------------------------------------------------------

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        boolean on = ModConfig.INSTANCE.enabled;
        panel(canvas, 0, 0, WIDTH, HEIGHT);
        canvas.fill(108, 8, 1, 214, 0xFF8B8B8B);
        canvas.fill(109, 8, 1, 214, 0xFFFFFFFF);

        canvas.text(title, 10, 9, TEXT, false);
        for (int i = 0; i < side.size(); i++) {
            Part part = side.get(i);
            boolean lit = lit(part);
            switch (i) {
                case 5 -> {
                    button(canvas, part, GREY, lit);
                    Part.center(canvas, font, Setting.board("target"), 57, 140, 88, 0xFFC8C8C8);
                    Part.center(canvas, font, language(), 57, 151, 88, 0xFFFFFFFF);
                }
                case 6 -> button(canvas, font, part, lookLabel(), GREY, lit);
                case 7 -> button(canvas, font, part, power(), on ? GREEN : RED, lit);
                default -> button(canvas, font, part, Setting.board(TABS[i]), i == open ? 0xFF3E5F8A : GREY, lit);
            }
        }
        Part.write(canvas, font, Setting.option("enabled"), 10, 192, 94, SMALL_TEXT, false);

        for (int i = 0; open == 0 && i < LINES.length; i++) drawEngine(canvas, font, i);
        for (Row row : rows) drawRow(canvas, font, row);
    }

    private void drawEngine(Canvas canvas, Font font, int line) {
        int y = engineY(line);
        if (line > 0) rule(canvas, y - 4);
        State state = state(line);
        Component status = Setting.board(state == State.NO_KEY ? "no_key" : state == State.READY ? "ready" : "fault");
        Part.write(canvas, font, Component.literal(LINES[line].displayName), PAGE_X + 4, y + 6, 88, TEXT, false);
        Part.write(canvas, font, status, PAGE_X + 4, y + 18, 88, state == State.READY ? GREEN : state == State.FAULT ? RED : SMALL_TEXT, false);

        for (Part part : parts) {
            boolean lit = lit(part);
            if (part instanceof ChatPick pick && pick.line == line) {
                button(canvas, font, part, Setting.board("chat"), line == chatLine() ? GREEN : GREY, lit);
            } else if (part instanceof ItemPick pick && pick.line == line) {
                button(canvas, font, part, Setting.board("item"), itemOn(line) ? GREEN : GREY, lit);
            } else if (part instanceof EngineName name && name.line == line) {
                button(canvas, font, part, Card.text(LINES[line] == TranslationProvider.GOOGLE ? "test" : "key"), GREY, lit);
            }
        }
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        if (row.index > 0) rule(canvas, row.y - 3);
        Part.write(canvas, font, row.setting.title(), row.x + 4, row.y + 2, 274, TEXT, false);
        List<FormattedCharSequence> lines = Part.wrap(font, row.setting.note(), NOTE_WIDTH);
        for (int i = 0; i < Math.min(NOTE_LINES, lines.size()); i++) {
            canvas.text(lines.get(i), row.x + 4, row.y + 13 + i * 10, SMALL_TEXT, false);
        }
        if (lines.size() > NOTE_LINES && !Language.getInstance().isDefaultRightToLeft()) {
            canvas.text(Component.literal(".."), row.x + 4 + font.width(lines.get(NOTE_LINES - 1)), row.y + 3 + NOTE_LINES * 10, SMALL_TEXT, false);
        }

        int y = buttonY(row);
        boolean lit = lit(row);
        switch (row.setting) {
            case Setting.Toggle toggle -> button(canvas, font, BUTTON_X, y, BUTTON_WIDTH, toggle.value(), toggle.on() ? GREEN : RED, lit);
            case Setting.Dial dial -> {
                button(canvas, font, BUTTON_X, y, STEP_WIDTH, Component.literal("-"), GREY, litSign(row, -1));
                button(canvas, font, BUTTON_X + BUTTON_WIDTH - STEP_WIDTH, y, STEP_WIDTH, Component.literal("+"), GREY, litSign(row, 1));
                canvas.fill(BUTTON_X + STEP_WIDTH, y, BUTTON_WIDTH - STEP_WIDTH * 2, 18, 0xFF000000);
                Part.center(canvas, font, dial.value(), BUTTON_X + BUTTON_WIDTH / 2, y + 5, BUTTON_WIDTH - STEP_WIDTH * 2 - 2, 0xFFFFFFFF);
            }
            default -> {
                Component value = row.setting.value();
                button(canvas, font, BUTTON_X, y, BUTTON_WIDTH, value.getString().isEmpty() ? CommonComponents.ELLIPSIS : value, GREY, lit);
            }
        }
    }

    private static int buttonY(Row row) {
        return row.y + 12;
    }

    private static void rule(Canvas canvas, int y) {
        canvas.fill(PAGE_X + 4, y, 278, 1, 0xFFA6A6A6);
    }

    /** The game's own container: black outline, light from the upper left. */
    private static void panel(Canvas canvas, int x, int y, int width, int height) {
        canvas.fill(x + 2, y, width - 4, height, 0xFF000000);
        canvas.fill(x, y + 2, width, height - 4, 0xFF000000);
        canvas.fill(x + 1, y + 1, width - 2, height - 2, 0xFF000000);
        canvas.fill(x + 2, y + 1, width - 5, 2, 0xFFFFFFFF);
        canvas.fill(x + 1, y + 2, 2, height - 5, 0xFFFFFFFF);
        canvas.fill(x + 3, y + height - 3, width - 5, 2, 0xFF555555);
        canvas.fill(x + width - 3, y + 3, 2, height - 5, 0xFF555555);
        canvas.fill(x + 3, y + 3, width - 6, height - 6, 0xFFC6C6C6);
    }

    private static void button(Canvas canvas, Part part, int color, boolean lit) {
        button(canvas, part.x, part.y, part.width, part.height, color, lit);
    }

    private static void button(Canvas canvas, int x, int y, int width, int height, int color, boolean lit) {
        canvas.fill(x, y, width, height, lit ? 0xFFFFFFFF : 0xFF000000);
        canvas.fill(x + 1, y + 1, width - 2, height - 2, color);
        canvas.fill(x + 1, y + 1, width - 2, 1, 0x60FFFFFF);
        canvas.fill(x + 1, y + 2, 1, height - 3, 0x60FFFFFF);
        canvas.fill(x + 1, y + height - 3, width - 2, 2, 0x50000000);
    }

    private static void button(Canvas canvas, Font font, Part part, Component label, int color, boolean lit) {
        button(canvas, part, color, lit);
        Part.center(canvas, font, label, part.x + part.width / 2, part.y + (part.height - 8) / 2, part.width - 4, 0xFFFFFFFF);
    }

    private static void button(Canvas canvas, Font font, int x, int y, int width, Component label, int color, boolean lit) {
        button(canvas, x, y, width, 18, color, lit);
        Part.center(canvas, font, label, x + width / 2, y + 5, width - 4, 0xFFFFFFFF);
    }

    // ---- hands --------------------------------------------------------------------------

    @Override
    int signUnderHand(Row row) {
        if (handY < buttonY(row) || handY >= buttonY(row) + 18) return 0;
        if (handX >= BUTTON_X && handX < BUTTON_X + STEP_WIDTH) return -1;
        return handX >= BUTTON_X + BUTTON_WIDTH - STEP_WIDTH && handX < BUTTON_X + BUTTON_WIDTH ? 1 : 0;
    }

    /** The explanation is already on the board, except where it had to be cut short. */
    @Override
    boolean notesOnPaper() {
        Part part = hovered != null ? hovered : focused;
        return !(part instanceof Row row) || Part.wrap(font, row.setting.note(), NOTE_WIDTH).size() > NOTE_LINES;
    }

    private final class Tab extends Part {
        private final int page;

        Tab(int page) {
            super(9, 22 + page * 21, 96, 18);
            this.page = page;
        }

        @Override
        Component name() {
            return Setting.board(TABS[page]);
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 1);
            turnTo(page);
        }
    }
}
