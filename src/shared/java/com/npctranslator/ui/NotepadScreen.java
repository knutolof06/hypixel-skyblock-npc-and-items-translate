package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A notepad to tick off. What people change every day is on the first page, the rest behind it. */
public final class NotepadScreen extends EasyDesk {

    private static final int PAPER = 0xFFFBF8EE;
    private static final int INK = 0xFF33363B;
    private static final int PENCIL = 0xFF777B82;
    private static final int PEN = 0xFF2B4A9B;
    private static final int RED_PEN = 0xFFC23B30;
    private static final int RULE = 0xFFB9CFE3;

    private static final int PAGES = 4;
    private static final int X = 42;
    private static final int PAD_WIDTH = 320;
    private static final int TEXT_X = X + 38;
    private static final int EDGE = X + PAD_WIDTH - 12;
    private static final int VALUE_WIDTH = 88;
    private static final int SIGN_WIDTH = 14;

    private int open;

    public NotepadScreen(Screen parent) {
        super(parent, Design.NOTEPAD);
        turnTo(0);
    }

    private void turnTo(int page) {
        open = page;
        rows.clear();
        parts.clear();
        switch (page) {
            case 0 -> {
                parts.add(new PowerPart(X + 4, lineY(0), PAD_WIDTH - 8, 21));
                for (int g = 0; g < 4; g++) addLine(1 + g, g, 0);
                parts.add(new Leaf(1, X + 4, lineY(5), PAD_WIDTH - 8, 21));
                parts.add(new LanguagePart(X + 4, lineY(6), PAD_WIDTH - 8, 21));
            }
            case 1 -> {
                for (int i = 0; i < LINES.length; i++) {
                    parts.add(new ChatPick(i, X + 4, lineY(1 + i), 148, 21));
                    parts.add(new ItemPick(i, X + 153, lineY(1 + i), 66, 21));
                    parts.add(new EngineName(i, X + 220, lineY(1 + i), PAD_WIDTH - 224, 21));
                }
            }
            default -> {
                for (int i = 0; i < 6; i++) addLine(i, (page - 2) * 2 + i / 3, 1 + i % 3);
            }
        }
        parts.add(new LookPart(X + 12, 204, 100, 14));
        if (page > 0) parts.add(new Leaf(page - 1, EDGE - 70, 204, 20, 14));
        if (page < PAGES - 1) parts.add(new Leaf(page + 1, EDGE - 20, 204, 20, 14));
        // Someone on the keyboard goes on from the top of the new page.
        if (focused != null) focused = parts.get(0);
    }

    private void addLine(int line, int group, int index) {
        addRow(X + 4, lineY(line), PAD_WIDTH - 8, 21, group, index);
    }

    private static int lineY(int line) {
        return 38 + line * 23;
    }

    // ---- drawing ------------------------------------------------------------------------

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        drawPad(canvas);
        canvas.text(title, TEXT_X, 24, PEN, false);
        if (open == 1) {
            Part.write(canvas, font, Setting.board("chat"), TEXT_X, lineY(0) + 8, 110, PENCIL, false);
            Part.center(canvas, font, Setting.board("item"), X + 186, lineY(0) + 8, 66, PENCIL);
        }
        for (Part part : parts) {
            if (part.height == 21 && lit(part)) canvas.fill(part.x, part.y, part.width, 21, 0x50FFE46B);
            int y = part.y + 8;
            switch (part) {
                case PowerPart power -> {
                    tick(canvas, TEXT_X, y, ModConfig.INSTANCE.enabled);
                    line(canvas, font, y, power.name(), power(), ModConfig.INSTANCE.enabled ? PEN : RED_PEN);
                }
                case Row row -> drawRow(canvas, font, row);
                case LanguagePart language -> line(canvas, font, y, language.name(), language(), PEN);
                case ChatPick pick -> {
                    ring(canvas, TEXT_X, y, pick.line == chatLine());
                    Part.write(canvas, font, Component.literal(LINES[pick.line].displayName), TEXT_X + 15, y, 98, state(pick.line) == State.NO_KEY ? PENCIL : INK, false);
                }
                case ItemPick pick -> tick(canvas, pick.x + 29, y, itemOn(pick.line));
                case EngineName name -> drawStatus(canvas, font, name);
                case LookPart look -> stamp(canvas, font, look, lookLabel());
                case Leaf leaf when leaf.height == 21 -> line(canvas, font, y, Setting.board("engines"), shortName(chatLine()), PEN);
                case Leaf leaf -> {
                    stamp(canvas, font, leaf, Component.empty());
                    canvas.text(leaf.target < open ? LEFT : RIGHT, leaf.x + 8, leaf.y + 3, lit(leaf) ? RED_PEN : PEN, false);
                }
                default -> { }
            }
        }
        Part.center(canvas, font, Component.literal(open + 1 + "/" + PAGES), EDGE - 35, 207, 28, PENCIL);
    }

    private static void drawPad(Canvas canvas) {
        canvas.fill(X + 3, 12, PAD_WIDTH, 217, 0x50000000);
        canvas.fill(X - 2, 8, PAD_WIDTH + 4, 220, 0xFF7C5C3A);
        canvas.fill(X, 10, PAD_WIDTH, 216, 0xFFDDD8C8);
        canvas.fill(X, 10, PAD_WIDTH, 213, PAPER);
        for (int i = 0; i <= 7; i++) canvas.fill(X, lineY(i) - 2, PAD_WIDTH, 1, RULE);
        canvas.fill(X + 29, 10, 1, 213, 0xFFE39A94);
        // The wire that holds the sheets.
        for (int x = X + 10; x < X + PAD_WIDTH - 8; x += 15) {
            canvas.fill(x, 13, 5, 5, 0xFF4A4036);
            canvas.fill(x + 1, 3, 3, 12, 0xFF8D9298);
            canvas.fill(x + 1, 3, 1, 12, 0xFFD5D8DB);
        }
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        int y = row.y + 8;
        Component value = row.setting.value().getString().isEmpty() ? CommonComponents.ELLIPSIS : row.setting.value();
        if (row.setting instanceof Setting.Toggle toggle) tick(canvas, TEXT_X, y, toggle.on());
        if (!(row.setting instanceof Setting.Dial)) {
            line(canvas, font, y, row.setting.title(), value, row.setting instanceof Setting.Toggle toggle && !toggle.on() ? PENCIL : PEN);
            return;
        }
        Part.write(canvas, font, row.setting.title(), TEXT_X + 15, y, EDGE - VALUE_WIDTH - TEXT_X - 18, INK, false);
        canvas.text(LEFT, EDGE - VALUE_WIDTH + 4, y, litSign(row, -1) ? RED_PEN : PENCIL, false);
        canvas.text(RIGHT, EDGE - 9, y, litSign(row, 1) ? RED_PEN : PENCIL, false);
        Part.center(canvas, font, value, EDGE - VALUE_WIDTH / 2, y, VALUE_WIDTH - SIGN_WIDTH * 2 + 4, PEN);
    }

    private static void line(Canvas canvas, Font font, int y, Component label, Component value, int color) {
        int width = Math.min(VALUE_WIDTH, Part.widthOf(font, value));
        Part.write(canvas, font, label, TEXT_X + 15, y, EDGE - width - TEXT_X - 21, INK, false);
        Part.write(canvas, font, value, EDGE - width, y, VALUE_WIDTH, color, false);
    }

    /** A printed box and, if it is on, a tick that does not quite stay inside. */
    private static void tick(Canvas canvas, int x, int y, boolean on) {
        canvas.fill(x, y - 1, 9, 9, PENCIL);
        canvas.fill(x + 1, y, 7, 7, PAPER);
        if (!on) return;
        for (int i = 0; i < 3; i++) canvas.fill(x + 1 + i, y + 2 + i, 2, 2, PEN);
        for (int i = 0; i < 7; i++) canvas.fill(x + 4 + i, y + 4 - i, 1, 2, PEN);
    }

    private static void ring(Canvas canvas, int x, int y, boolean chosen) {
        canvas.fill(x + 2, y - 1, 5, 9, PENCIL);
        canvas.fill(x, y + 1, 9, 5, PENCIL);
        canvas.fill(x + 1, y, 7, 7, PENCIL);
        canvas.fill(x + 2, y, 5, 7, PAPER);
        canvas.fill(x + 1, y + 1, 7, 5, PAPER);
        if (chosen) canvas.fill(x + 3, y + 1, 4, 5, PEN);
        if (chosen) canvas.fill(x + 2, y + 2, 5, 3, PEN);
    }

    private static void drawStatus(Canvas canvas, Font font, EngineName name) {
        State state = state(name.line);
        Component status = Setting.board(state == State.NO_KEY ? "no_key" : state == State.READY ? "ready" : "fault");
        int width = Math.min(78, Part.widthOf(font, status));
        Part.write(canvas, font, status, EDGE - 10 - width, name.y + 8, 78, state == State.READY ? PEN : RED_PEN, false);
        canvas.text(RIGHT, EDGE - 6, name.y + 8, PENCIL, false);
    }

    private void stamp(Canvas canvas, Font font, Part part, Component label) {
        int color = lit(part) ? RED_PEN : PEN;
        canvas.fill(part.x, part.y, part.width, part.height, color);
        canvas.fill(part.x + 1, part.y + 1, part.width - 2, part.height - 2, PAPER);
        Part.center(canvas, font, label, part.x + part.width / 2 + 1, part.y + 3, part.width - 6, color);
    }

    // ---- hands --------------------------------------------------------------------------

    @Override
    int signUnderHand(Row row) {
        if (handX >= EDGE - VALUE_WIDTH && handX < EDGE - VALUE_WIDTH + SIGN_WIDTH) return -1;
        return handX >= EDGE - SIGN_WIDTH ? 1 : 0;
    }

    /** Turns to another page. */
    private final class Leaf extends Part {
        private final int target;

        Leaf(int target, int x, int y, int width, int height) {
            super(x, y, width, height);
            this.target = target;
        }

        @Override
        Component name() {
            return target == 1 ? Setting.board("engines") : Component.literal(target + 1 + "/" + PAGES);
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1.2f);
            turnTo(target);
        }
    }
}
