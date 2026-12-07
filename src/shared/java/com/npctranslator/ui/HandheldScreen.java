package com.npctranslator.ui;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.config.ModConfig.TranslationProvider;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * A handheld game from the age of four greens. The settings are its menu, and a villager reads out
 * what each of them does. The cross and both buttons work.
 */
public final class HandheldScreen extends Desk {

    private static final int DARK = 0xFF1E2A1A;
    private static final int DIM = 0xFF4B5E32;
    private static final int PALE = 0xFF8FA050;
    private static final int LIT = 0xFFC3CC7A;
    private static final String[] MENU = {"engines", "chat", "item", "voice", "bubble"};
    private static final int LINES_SPOKEN = 5;
    private static final float LETTERS_PER_SECOND = 50;
    private static final float PAUSE_SECONDS = 3;

    private enum Button { NONE, UP, DOWN, LEFT, RIGHT, A, B }

    private final List<Part> menu = new ArrayList<>();
    private final PowerPart power = new PowerPart(14, 18, 42, 14);
    private int open;
    private Button pressed = Button.NONE;
    private String speech = "";
    private float speaking;

    public HandheldScreen(Screen parent) {
        super(parent, Design.HANDHELD);
        for (int i = 0; i < MENU.length; i++) menu.add(new MenuEntry(i));
        menu.add(new LanguagePart(88, 88, 74, 12));
        menu.add(new LookPart(88, 100, 74, 12));
        turnTo(0);
    }

    private void turnTo(int page) {
        open = page;
        rows.clear();
        parts.clear();
        parts.addAll(menu);
        for (int i = 0; page == 0 && i < LINES.length; i++) {
            int y = 28 + i * 15;
            parts.add(new ChatPick(i, 170, y, 14, 14));
            parts.add(new EngineName(i, 185, y, 64, 14));
            parts.add(new ItemPick(i, 250, y, 50, 14));
        }
        for (int i = 0; page > 0 && i < 4; i++) addRow(171, 30 + i * 21, 144, 18, page - 1, i);
        parts.add(power);
    }

    @Override
    boolean notesOnPaper() {
        return false;
    }

    // ---- drawing ------------------------------------------------------------------------

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        boolean on = ModConfig.INSTANCE.enabled;
        canvas.picture(look.board(), 0, 0, 0, 0, WIDTH, HEIGHT, 512, 256);
        Part.center(canvas, font, title, 202, 211, 200, 0xFF5B5670);
        sprite(canvas, 17, 22, on ? 83 : 75, 0, 7, 7);
        sprite(canvas, 31, 22, 52, on ? 8 : 0, 22, 6);
        sprite(canvas, 368, 76, pressed == Button.A ? 26 : 0, 0, 25, 25);
        sprite(canvas, 337, 100, pressed == Button.B ? 26 : 0, 0, 25, 25);
        switch (pressed) {
            case UP -> canvas.fill(33, 77, 15, 15, 0x50000000);
            case DOWN -> canvas.fill(33, 109, 15, 15, 0x50000000);
            case LEFT -> canvas.fill(17, 93, 15, 15, 0x50000000);
            case RIGHT -> canvas.fill(49, 93, 15, 15, 0x50000000);
            default -> { }
        }

        frame(canvas, 85, 23, 80, 98);
        frame(canvas, 166, 23, 153, 98);
        frame(canvas, 85, 122, 234, 75);
        for (int i = 0; i < menu.size(); i++) {
            Component label = i < MENU.length ? Setting.board(MENU[i]) : i == MENU.length ? Setting.board("target") : lookLabel();
            if (i == open) sprite(canvas, 91, 30 + i * 12, 28, 28, 7, 7);
            Part.write(canvas, font, label, 101, 30 + i * 12, 60, DARK, false);
        }
        for (int i = 0; open == 0 && i < LINES.length; i++) drawEngine(canvas, font, i);
        for (Row row : rows) drawRow(canvas, font, row);
        speak(canvas, font, seconds);
        // Without power the crystals go pale.
        if (!on) canvas.fill(84, 22, 236, 176, 0xC4A9B07C);
    }

    private static void frame(Canvas canvas, int x, int y, int width, int height) {
        canvas.fill(x + 1, y + 1, width - 2, height - 2, DARK);
        canvas.fill(x + 2, y + 2, width - 4, height - 4, LIT);
        canvas.fill(x + 3, y + 3, width - 6, height - 6, PALE);
        canvas.fill(x + 4, y + 4, width - 8, height - 8, LIT);
    }

    private void drawEngine(Canvas canvas, Font font, int line) {
        int y = 31 + line * 15;
        sprite(canvas, 173, y, 40, line == chatLine() ? 28 : 38, 9, 8);
        Part.write(canvas, font, shortName(line), 187, y, 64, DARK, false);
        sprite(canvas, 254, y, 52, itemOn(line) ? 28 : 38, 9, 8);
        Part.write(canvas, font, itemKey(line), 266, y, 34, DIM, false);
        if (state(line) == State.NO_KEY) sprite(canvas, 305, y, 64, 28, 7, 8);
        if (state(line) == State.FAULT) sprite(canvas, 305, y, 74, 28, 7, 8);
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        int x = row.x + 4;
        int y = row.y + 5;
        switch (row.setting) {
            case Setting.Toggle toggle -> sprite(canvas, x, y - 1, toggle.on() ? 40 : 28, 48, 9, 9);
            case Setting.Dial dial -> {
                canvas.fill(x, y, 11, 7, DARK);
                canvas.fill(x + 1, y + 1, 9, 5, LIT);
                canvas.fill(x + 1, y + 1, (int) Math.round(1 + dial.turned() * 8), 5, DIM);
            }
            default -> sprite(canvas, x + 1, y, 28, 28, 7, 7);
        }
        Component reading = row.setting instanceof Setting.Dial dial && !dial.named() ? Component.empty() : row.setting.value();
        int width = Part.widthOf(font, reading);
        Part.write(canvas, font, row.setting.label(), x + 16, y, 116 - width, DARK, false);
        canvas.text(reading, 311 - width, y, DIM, false);
    }

    private void speak(Canvas canvas, Font font, float seconds) {
        Part about = cardOpen() ? null : hovered != null ? hovered : focused;
        if (about instanceof MenuEntry) about = null;
        Component name = about == null ? title : about.name();
        Component note = about == null
                ? Component.translatable("npctranslator.welcome.line2", Component.translatable("npctranslator.button"),
                        NPCTranslatorClient.itemKeys.get(TranslationProvider.GOOGLE).getTranslatedKeyMessage())
                : about.note();
        if (!note.getString().equals(speech)) {
            speech = note.getString();
            speaking = 0;
        }
        speaking += seconds;

        // Arabic letters grow when they join.
        int room = Language.getInstance().isDefaultRightToLeft() ? 160 : 184;
        List<String> lines = font.getSplitter().splitLines(note, room, Style.EMPTY).stream().map(FormattedText::getString).toList();
        boolean paged = lines.size() > LINES_SPOKEN;
        float at = speaking;
        int first = 0;
        // Long explanations come in pages, and start over after the last one.
        while (paged) {
            float needed = letters(lines, first) / LETTERS_PER_SECOND + PAUSE_SECONDS;
            if (at < needed) break;
            at -= needed;
            first = first + LINES_SPOKEN < lines.size() ? first + LINES_SPOKEN : 0;
        }
        int left = Math.round(at * LETTERS_PER_SECOND);
        boolean talking = left < letters(lines, first);
        boolean beat = speaking * 6 % 2 < 1;

        sprite(canvas, 93, 134, 0, 28, 25, 24);
        if (talking && beat) canvas.fill(101, 150, 5, 1, DARK);
        Part.write(canvas, font, name, 126, 130, 186, DARK, false);
        for (int i = first; i < Math.min(lines.size(), first + LINES_SPOKEN); i++) {
            String line = lines.get(i);
            int length = line.codePointCount(0, line.length());
            String said = line.substring(0, line.offsetByCodePoints(0, Math.clamp(left, 0, length)));
            canvas.text(Component.literal(said), 126, 142 + (i - first) * 10, DIM, false);
            left -= length;
        }
        if (paged && !talking) sprite(canvas, 306, beat ? 187 : 188, 52, 48, 7, 4);
    }

    /** How many letters the page that starts with this line has. */
    private static int letters(List<String> lines, int first) {
        return lines.stream().skip(first).limit(LINES_SPOKEN).mapToInt(line -> line.codePointCount(0, line.length())).sum();
    }

    // ---- buttons ------------------------------------------------------------------------

    private Button buttonUnderHand() {
        if (Math.hypot(handX - 380, handY - 88) < 13) return Button.A;
        if (Math.hypot(handX - 349, handY - 112) < 13) return Button.B;
        double x = handX - 40;
        double y = handY - 100;
        if (Math.abs(x) < 9 && Math.abs(y) < 25) return y < 0 ? Button.UP : Button.DOWN;
        if (Math.abs(y) < 9 && Math.abs(x) < 25) return x < 0 ? Button.LEFT : Button.RIGHT;
        return Button.NONE;
    }

    @Override
    boolean pressCasing() {
        pressed = buttonUnderHand();
        switch (pressed) {
            case UP -> focus(-1);
            case DOWN -> focus(1);
            case LEFT -> sideways(-1);
            case RIGHT -> sideways(1);
            case A -> {
                if (focused == null) focus(1);
                else focused.use(1);
            }
            case B -> {
                if (cardOpen()) closeCard();
                else onClose();
            }
            case NONE -> { }
        }
        return pressed != Button.NONE;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        pressed = Button.NONE;
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        pressed = Button.NONE;
        super.removed();
    }

    private final class MenuEntry extends Part {
        private final int page;

        MenuEntry(int page) {
            super(88, 28 + page * 12, 74, 12);
            this.page = page;
        }

        @Override
        Component name() {
            return Setting.board(MENU[page]);
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.8f);
            turnTo(page);
        }
    }
}
