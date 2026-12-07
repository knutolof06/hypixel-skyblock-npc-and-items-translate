package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.time.LocalTime;

/** The departure board of a railway station. Every cell is a flap that turns over when its text changes. */
public final class StationScreen extends Desk {

    private static final int WHITE = 0xFFEEF0EA;
    private static final int YELLOW = 0xFFF2C230;
    private static final int GREEN = 0xFF7FCE8B;
    private static final int RED = 0xFFEF6A58;
    private static final int GREY = 0xFF8F989F;

    private final Flap[][] engineFlaps = new Flap[LINES.length][4];
    private final Flap[][] rowFlaps = new Flap[16][2];

    public StationScreen(Screen parent) {
        super(parent, Design.STATION);
        parts.add(new PowerPart(12, 10, 16, 24));
        parts.add(new LanguagePart(36, 12, 208, 20));
        parts.add(new LookPart(252, 14, 84, 16));
        for (int i = 0; i < LINES.length; i++) {
            int y = engineY(i);
            parts.add(new ChatPick(i, 8, y, 62, 12));
            parts.add(new EngineName(i, 72, y, 138, 12) {
                /** The status at the end of the line belongs to the name. */
                @Override
                boolean contains(double px, double py) {
                    return super.contains(px, py) || px < 396 && super.contains(px - 208, py);
                }
            });
            parts.add(new ItemPick(i, 212, y, 66, 12));
            for (int f = 0; f < 4; f++) engineFlaps[i][f] = new Flap(i * 0.06f + f * 0.03f);
        }
        for (int g = 0; g < 4; g++) {
            for (int i = 0; i < 4; i++) {
                addRow(groupX(g) + 52, groupY(g) + i * 13, 139, 12, g, i);
                for (int f = 0; f < 2; f++) rowFlaps[g * 4 + i][f] = new Flap(0.3f + g * 0.05f + i * 0.04f + f * 0.03f);
            }
        }
    }

    private static int engineY(int line) {
        return 48 + line * 13;
    }

    private static int groupX(int group) {
        return 8 + 197 * (group % 2);
    }

    private static int groupY(int group) {
        return 119 + 54 * (group / 2);
    }

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        boolean on = ModConfig.INSTANCE.enabled;
        canvas.picture(look.board(), 0, 0, 0, 0, WIDTH, HEIGHT, 512, 256);
        sprite(canvas, 15, 13, on ? 0 : 10, 0, 9, 9);
        sprite(canvas, 15, 22, on ? 30 : 20, 0, 9, 9);
        Part.write(canvas, font, Setting.board("target"), 60, 13, 184, 0xFF9DBDE2, false);
        Part.write(canvas, font, language(), 60, 22, 184, WHITE, false);
        Part.center(canvas, font, lookLabel(), 294, 18, 68, 0xFF16181A);
        drawClock(canvas);

        Part.write(canvas, font, Setting.board("chat"), 12, 38, 56, 0xFF9AA3AA, false);
        Part.write(canvas, font, Setting.board("engines"), 76, 38, 130, 0xFF9AA3AA, false);
        Part.write(canvas, font, Setting.board("item"), 216, 38, 60, 0xFF9AA3AA, false);
        for (int i = 0; i < LINES.length; i++) drawEngine(canvas, font, seconds, i, on);

        for (int g = 0; g < 4; g++) Part.center(canvas, font, Setting.board(Setting.GROUPS[g]), groupX(g) + 25, groupY(g) + 31, 50, WHITE);
        for (Row row : rows) drawRow(canvas, font, seconds, row);
    }

    private void drawEngine(Canvas canvas, Font font, float seconds, int line, boolean on) {
        Flap[] flaps = engineFlaps[line];
        int y = engineY(line);
        boolean chat = on && line == chatLine();
        boolean item = on && itemOn(line);
        State state = state(line);
        String status = switch (state) {
            case NO_KEY -> "no_key";
            case READY -> "ready";
            case FAULT -> "fault";
        };
        Component name = Component.literal(LINES[line].displayName);
        flaps[0].draw(canvas, font, seconds, 8, y, 62, new Face(Component.empty(), WHITE, chat ? 0 : -1));
        flaps[1].draw(canvas, font, seconds, 72, y, 138, new Face(name, chat ? YELLOW : WHITE, -1));
        flaps[2].draw(canvas, font, seconds, 212, y, 66, new Face(item ? itemKey(line) : Component.empty(), YELLOW, item ? 12 : -1));
        flaps[3].draw(canvas, font, seconds, 280, y, 116, new Face(on ? Setting.board(status) : Component.empty(),
                state == State.READY ? GREEN : state == State.FAULT ? RED : GREY, -1));
    }

    private void drawRow(Canvas canvas, Font font, float seconds, Row row) {
        Flap[] flaps = rowFlaps[row.group * 4 + row.index];
        // "On: off" reads badly, so the main switch of a group carries the group's name.
        Component label = row.index == 0 && row.group > 1 ? Setting.board(Setting.GROUPS[row.group]) : row.setting.label();
        Setting.Dial nameless = row.setting instanceof Setting.Dial dial && !dial.named() ? dial : null;
        Component value = nameless == null ? row.setting.value() : Component.empty();
        boolean off = row.setting instanceof Setting.Toggle toggle && !toggle.on();
        flaps[0].draw(canvas, font, seconds, row.x, row.y, 82, new Face(label, nameless == null ? WHITE : YELLOW, -1));
        flaps[1].draw(canvas, font, seconds, row.x + 84, row.y, 55, new Face(value, off ? GREY : YELLOW, -1));
        for (int i = 0; nameless != null && i < nameless.stops(); i++) {
            boolean here = i == Math.round(nameless.turned() * (nameless.stops() - 1));
            canvas.fill(row.x + 88 + i * 7, row.y + 4, 4, 4, here ? YELLOW : 0xFF4A5157);
        }
        if (row.setting instanceof Setting.Push && value.getString().isEmpty()) sprite(canvas, row.x + 88, row.y + 3, 24, 10, 5, 5);
    }

    private static void drawClock(Canvas canvas) {
        LocalTime now = LocalTime.now();
        hand(canvas, (now.getHour() % 12 + now.getMinute() / 60.0) / 12, 8, 2, 0xFF16181A);
        hand(canvas, now.getMinute() / 60.0, 12, 1, 0xFF16181A);
        hand(canvas, now.getSecond() / 60.0, 12, 1, 0xFFC23324);
        canvas.fill(367, 17, 3, 3, 0xFFC23324);
    }

    private static void hand(Canvas canvas, double turn, int length, int width, int color) {
        double angle = turn * Math.PI * 2;
        for (int i = 0; i <= length; i++) {
            canvas.fill((int) Math.round(368 + Math.sin(angle) * i), (int) Math.round(18 - Math.cos(angle) * i), width, width, color);
        }
    }

    /** @param icon where its picture starts on the sheet, or -1 */
    private record Face(Component text, int color, int icon) {
        boolean same(Face other) {
            return color == other.color && icon == other.icon && text.getString().equals(other.text.getString());
        }
    }

    private final class Flap {
        private static final float TURN_SECONDS = 0.18f;

        private Face shown = new Face(Component.empty(), WHITE, -1);
        private Face next;
        private float turned;

        /** A new board starts blank and its flaps fall one after another. */
        Flap(float wait) {
            turned = -wait / TURN_SECONDS;
        }

        void draw(Canvas canvas, Font font, float seconds, int x, int y, int width, Face wanted) {
            if (next == null && !wanted.same(shown)) next = wanted;
            turned += seconds / TURN_SECONDS;
            if (next == null) turned = Math.min(0, turned);
            if (turned >= 1) {
                shown = next;
                next = null;
                turned = 0;
            }

            canvas.fill(x, y, width, 11, 0xFF2B2F33);
            canvas.fill(x, y, width, 1, 0xFF3A4046);
            canvas.fill(x, y + 6, width, 5, 0xFF24282B);
            if (turned <= 0) {
                print(canvas, font, x, y, width, shown);
            } else {
                // The leaf is seen edge-on halfway, which is when the text changes.
                float height = Math.abs(1 - 2 * turned);
                canvas.pose().pushMatrix();
                canvas.pose().translate(0, (y + 5.5f) * (1 - height));
                canvas.pose().scale(1, height);
                canvas.fill(x, y, width, 11, 0xFF343A3F);
                print(canvas, font, x, y, width, turned < 0.5f ? shown : next);
                canvas.pose().popMatrix();
            }
            canvas.fill(x, y + 5, width, 1, 0x8C0A0B0C);
            canvas.fill(x, y + 4, 1, 3, 0xFF0E0F11);
            canvas.fill(x + width - 1, y + 4, 1, 3, 0xFF0E0F11);
        }

        private void print(Canvas canvas, Font font, int x, int y, int width, Face face) {
            int iconX = face.icon == 0 ? x + width / 2 - 5 : x + 6;
            if (face.icon >= 0) sprite(canvas, iconX, y + 2, face.icon, 10, 11, 7);
            int at = face.icon >= 0 ? x + 22 : x + 4;
            Part.write(canvas, font, face.text, at, y + 2, x + width - 2 - at, face.color, false);
        }
    }
}
