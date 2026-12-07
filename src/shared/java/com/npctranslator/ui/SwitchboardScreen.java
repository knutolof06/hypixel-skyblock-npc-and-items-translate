package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A manual telephone exchange. Five engines are five lines. The red cord carries chat to one of
 * them; a yellow cord per line carries item translation.
 */
public final class SwitchboardScreen extends Desk {

    private static final int CHAT_JACK_Y = 82;
    private static final int ITEM_JACK_Y = 105;
    private static final int HOLE_Y = 138;
    private static final int CHAT_HOLE_X = 28;
    private static final int LABEL = 0xFFF3EBD3;
    private static final int VALUE = 0xFFFFD98A;

    private final Plug chatPlug = new Plug(16);
    private final Plug[] itemPlugs = new Plug[LINES.length];

    public SwitchboardScreen(Screen parent) {
        super(parent, Design.SWITCHBOARD);
        parts.add(new LookPart(14, 13, 118, 20));
        parts.add(new LanguagePart(147, 14, 188, 18));
        for (int i = 0; i < LINES.length; i++) parts.add(new EngineName(i, stripX(i) + 1, 40, stripWidth(i) - 2, 30));
        for (int i = 0; i < LINES.length; i++) parts.add(new ChatPick(i, jackX(i) - 20, CHAT_JACK_Y - 8, 28, 17));
        for (int i = 0; i < LINES.length; i++) parts.add(new ItemPick(i, jackX(i) - 20, ITEM_JACK_Y - 8, 28, 17));
        parts.add(new PowerPart(343, 37, 46, 84));
        for (int g = 0; g < 4; g++) {
            for (int i = 0; i < 4; i++) addRow(15 + g * 96, 162 + i * 14, 86, 13, g, i);
        }

        chatPlug.jumpTo(CHAT_HOLE_X, HOLE_Y, jackX(chatLine()), CHAT_JACK_Y);
        for (int i = 0; i < LINES.length; i++) {
            itemPlugs[i] = new Plug(12);
            itemPlugs[i].jumpTo(holeX(i), HOLE_Y, itemOn(i) ? jackX(i) : holeX(i), itemOn(i) ? ITEM_JACK_Y : HOLE_Y);
        }
    }

    private static int stripX(int line) {
        return 14 + line * 52 + (line > 4 ? 13 : 0);
    }

    /** The fifth strip is wider: OpenRouter has the longest name. */
    private static int stripWidth(int line) {
        return line == 4 ? 62 : 49;
    }

    private static int jackX(int line) {
        return stripX(line) + (line == 4 ? 30 : 24);
    }

    private static int holeX(int line) {
        return jackX(line) + 10;
    }

    @Override
    int[] chatSpot(int line) {
        return new int[]{jackX(line), CHAT_JACK_Y};
    }

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        canvas.picture(look.board(), 0, 0, 0, 0, WIDTH, HEIGHT, 512, 256);
        // Stamped into the brass: a dark letter with a lit lower edge.
        Part.center(canvas, font, lookLabel(), 73, 20, 90, 0xFFEFD58A);
        Part.center(canvas, font, lookLabel(), 73, 19, 90, 0xFF4E3913);
        Part.center(canvas, font, language(), 241, 19, 168, look.ink());

        for (int i = 0; i < LINES.length; i++) drawLine(canvas, font, i);
        sprite(canvas, 354, 48, ModConfig.INSTANCE.enabled ? 0 : 26, 40, 24, 62);

        int[] tapeX = {16, 115, 209, 309};
        int[] tapeRoom = {58, 52, 56, 50};
        for (int i = 0; i < 4; i++) {
            Part.write(canvas, font, Setting.board(Setting.GROUPS[i]), tapeX[i] + 4, 151, tapeRoom[i], look.ink(), false);
        }
        for (Row row : rows) drawRow(canvas, font, row);
        drawCords(canvas, seconds);
    }

    private void drawLine(Canvas canvas, Font font, int line) {
        int lamp = !ModConfig.INSTANCE.enabled ? 3 : state(line).ordinal();
        int middle = stripX(line) + stripWidth(line) / 2;
        sprite(canvas, middle - 5, 42, 80 + lamp * 11, 0, 9, 9);
        boolean pressed = held instanceof EngineName name && name.line == line;
        Part.center(canvas, font, shortName(line), middle, 59, stripWidth(line) - 2, pressed ? look.accent() : look.ink());

        Component key = itemKey(line);
        if (key.getString().isEmpty()) return;
        int room = Math.min(Part.widthOf(font, key), 30);
        Paper.strip(canvas, holeX(line) + 9, 133 + line % 2, room + 5, 10, line * 11, 1, 0.3f);
        Part.write(canvas, font, key, holeX(line) + 12, 134 + line % 2, room, look.ink(), false);
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        int x = row.x;
        int y = row.y;
        switch (row.setting) {
            case Setting.Toggle toggle -> sprite(canvas, x, y + 1, toggle.on() ? 16 : 0, 0, 14, 11);
            case Setting.Dial dial -> {
                sprite(canvas, x, y, 64, 0, 13, 13);
                pointer(canvas, x + 6, y + 6, dial, 0xFFF7F0DC);
            }
            default -> sprite(canvas, x, y + 1, row == held ? 48 : 32, 0, 14, 11);
        }
        boolean nameless = row.setting instanceof Setting.Dial dial && !dial.named();
        writeRow(canvas, font, row.setting, x + 19, y + 3, 67, nameless ? VALUE : LABEL, VALUE, true);
    }

    private void drawCords(Canvas canvas, float seconds) {
        for (int i = 0; i < LINES.length; i++) {
            itemPlugs[i].moveTo(itemOn(i) ? jackX(i) : holeX(i), itemOn(i) ? ITEM_JACK_Y : HOLE_Y, seconds);
            itemPlugs[i].draw(canvas, seconds, 0xFFCF9D2C, 0xFFEBC25A, 0xFF8A6414, 1);
        }
        if (carrying) chatPlug.holdAt((float) handX, (float) handY);
        else chatPlug.moveTo(jackX(chatLine()), CHAT_JACK_Y, seconds);
        chatPlug.draw(canvas, seconds, 0xFFB0392D, 0xFFD65C47, 0xFF74211A, 0);
    }

    /** The loose end of a cord. A hand holds it, or it travels to its socket by itself. */
    private final class Plug {
        private final Cord cord;
        private float fromX;
        private float fromY;
        private float x;
        private float y;

        Plug(float slack) {
            cord = new Cord(slack);
        }

        void jumpTo(float fromX, float fromY, float x, float y) {
            this.fromX = fromX;
            this.fromY = fromY;
            this.x = x;
            this.y = y;
            cord.place(fromX, fromY, x, y);
        }

        void holdAt(float x, float y) {
            this.x = x;
            this.y = y;
        }

        void moveTo(float targetX, float targetY, float seconds) {
            x = glide(x, targetX, 14, seconds);
            y = glide(y, targetY, 14, seconds);
        }

        void draw(Canvas canvas, float seconds, int body, int light, int dark, int kind) {
            cord.move(fromX, fromY, x, y, seconds);
            if (Math.hypot(x - fromX, y - fromY) < 1) {
                sprite(canvas, Math.round(x) - 3, Math.round(y) - 13, kind * 8, 16, 7, 15);
                return;
            }
            cord.draw(canvas, body, light, dark);
            sprite(canvas, Math.round(x) - 4, Math.round(y) - 4, 16 + kind * 10, 16, 9, 9);
        }
    }
}
