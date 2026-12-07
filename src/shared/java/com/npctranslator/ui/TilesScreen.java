package com.npctranslator.ui;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.config.ModConfig.TranslationProvider;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Buttons too big to miss, with large print. The pictures are the game's own items, so they follow
 * the player's resource pack.
 */
public final class TilesScreen extends EasyDesk {

    private static final int HOME = -1;
    private static final String[] PAGES = {"engines", "chat", "item", "voice", "bubble"};
    /** The pages, then language and look. */
    private static final int[] COLORS = {0xFF157788, 0xFF35499D, 0xFFB5580E, 0xFF557A20, 0xFF6B2A9C, 0xFF74482A, 0xFF96307F};
    private static final Identifier[] ICONS = {icon("item/ender_eye"), icon("item/writable_book"), icon("item/diamond_sword"),
            icon("item/goat_horn"), icon("item/name_tag"), icon("item/map"), icon("item/painting")};
    private static final Identifier TORCH = icon("block/redstone_torch");
    private static final Identifier TORCH_OFF = icon("block/redstone_torch_off");
    private static final int GREY = 0xFF50555B;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int SIGN_Y = 79;

    private int open;

    public TilesScreen(Screen parent) {
        super(parent, Design.TILES);
        turnTo(HOME);
    }

    private static Identifier icon(String name) {
        return Identifier.withDefaultNamespace("textures/" + name + ".png");
    }

    private void turnTo(int page) {
        open = page;
        rows.clear();
        parts.clear();
        if (page == HOME) {
            for (int i = 0; i < PAGES.length; i++) parts.add(new Page(i, i % 4 * 103, i / 4 * 119, 111));
            parts.add(new LanguagePart(103, 119, 95, 111));
            parts.add(new LookPart(206, 119, 95, 111));
            parts.add(new PowerPart(309, 119, 95, 111));
        } else {
            parts.add(new Page(HOME, 0, 0, HEIGHT));
            for (int i = 0; page == 0 && i < LINES.length; i++) {
                parts.add(new ChatPick(i, 103, i * 47, 136, 42));
                parts.add(new ItemPick(i, 246, i * 47, 64, 42));
                parts.add(new EngineName(i, 317, i * 47, 87, 42));
            }
            for (int i = 0; page > 0 && i < 4; i++) addRow(103 + i % 2 * 154, i / 2 * 119, 147, 111, page - 1, i);
        }
        // Someone on the keyboard goes on from the first button of the new page.
        if (focused != null) focused = parts.get(0);
    }

    // ---- drawing ------------------------------------------------------------------------

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        for (int i = 0; i < parts.size(); i++) {
            switch (parts.get(i)) {
                case Page page when page.target == HOME -> drawBack(canvas, font, page);
                case Page page -> drawTile(canvas, font, page, COLORS[i], ICONS[i], page.name(), summary(i));
                case LanguagePart part -> drawTile(canvas, font, part, COLORS[i], ICONS[i], Setting.board("target"), language());
                case LookPart part -> drawTile(canvas, font, part, COLORS[i], ICONS[i], lookLabel(), Component.empty());
                case PowerPart part -> {
                    boolean on = ModConfig.INSTANCE.enabled;
                    drawTile(canvas, font, part, on ? GREEN : RED, on ? TORCH : TORCH_OFF, power(), Setting.option("enabled"));
                }
                case ChatPick pick -> {
                    State state = state(pick.line);
                    Component status = Setting.board(state == State.NO_KEY ? "no_key" : state == State.READY ? "ready" : "fault");
                    tile(canvas, pick, pick.line == chatLine() ? GREEN : GREY);
                    big(canvas, font, shortName(pick.line), 171, pick.y + 6, 128);
                    small(canvas, font, Component.empty().append(Setting.board("chat")).append(": ").append(status), 171, pick.y + 26, 128);
                }
                case ItemPick pick -> {
                    Component key = itemKey(pick.line);
                    tile(canvas, pick, itemOn(pick.line) ? GREEN : GREY);
                    boolean keyFits = !key.getString().isEmpty() && Part.widthOf(font, key) <= 24;
                    picture(canvas, ICONS[2], keyFits ? 258 : 270, pick.y + 6, 1);
                    if (keyFits) canvas.text(key, 279, pick.y + 11, WHITE, true);
                    small(canvas, font, Setting.board("item"), 278, pick.y + 26, 58);
                }
                case EngineName name -> {
                    tile(canvas, name, state(name.line) == State.FAULT ? RED : COLORS[0]);
                    small(canvas, font, Card.text(LINES[name.line] == TranslationProvider.GOOGLE ? "test" : "key"), 360, name.y + 16, 80);
                }
                case Row row -> drawRow(canvas, font, row);
                default -> { }
            }
        }
    }

    /** What a page is set to, seen from outside. */
    private Component summary(int page) {
        if (page == 0) return shortName(chatLine());
        Setting first = settings[page - 1][0];
        return page > 2 ? first.value() : Component.empty().append(first.label()).append(": ").append(first.value());
    }

    private void tile(Canvas canvas, Part part, int color) {
        canvas.fill(part.x, part.y, part.width, part.height, lit(part) ? WHITE : 0xFF16171A);
        canvas.fill(part.x + 2, part.y + 2, part.width - 4, part.height - 4, color);
        canvas.fill(part.x + 2, part.y + 2, part.width - 4, 2, 0x38FFFFFF);
        canvas.fill(part.x + 2, part.y + part.height - 6, part.width - 4, 4, 0x48000000);
    }

    private void drawTile(Canvas canvas, Font font, Part part, int color, Identifier icon, Component label, Component below) {
        int middle = part.x + part.width / 2;
        tile(canvas, part, color);
        picture(canvas, icon, middle - 16, part.y + 14, 2);
        big(canvas, font, label, middle, part.y + 56, 87);
        small(canvas, font, below, middle, part.y + 82, 87);
    }

    private void drawBack(Canvas canvas, Font font, Page page) {
        tile(canvas, page, COLORS[open]);
        picture(canvas, ICONS[open], 31, 40, 2);
        big(canvas, font, Setting.board(PAGES[open]), 47, 84, 87);
        large(canvas, LEFT, 43, 160);
        small(canvas, font, page.name(), 47, 184, 87);
    }

    private void drawRow(Canvas canvas, Font font, Row row) {
        int middle = row.x + row.width / 2;
        Component value = row.setting.value().getString().isEmpty() ? CommonComponents.ELLIPSIS : row.setting.value();
        tile(canvas, row, row.setting instanceof Setting.Toggle toggle ? toggle.on() ? GREEN : RED : row.setting instanceof Setting.Dial ? COLORS[open] : GREY);
        List<FormattedCharSequence> lines = Part.wrap(font, row.setting.title(), row.width - 14);
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            canvas.text(lines.get(i), middle - font.width(lines.get(i)) / 2, row.y + 10 + i * 10, WHITE, true);
        }
        big(canvas, font, value, middle, row.y + (row.setting instanceof Setting.Dial ? 50 : 60), row.width - 10);
        if (!(row.setting instanceof Setting.Dial)) return;
        for (int sign = -1; sign <= 1; sign += 2) {
            int x = signX(row, sign);
            canvas.fill(x, row.y + SIGN_Y, 62, 22, litSign(row, sign) ? WHITE : 0xFF16171A);
            canvas.fill(x + 1, row.y + SIGN_Y + 1, 60, 20, GREY);
            big(canvas, font, Component.literal(sign < 0 ? "-" : "+"), x + 31, row.y + SIGN_Y + 4, 60);
        }
    }

    private static int signX(Row row, int sign) {
        return sign < 0 ? row.x + 8 : row.x + row.width - 70;
    }

    private static void picture(Canvas canvas, Identifier icon, int x, int y, int size) {
        canvas.pose().pushMatrix();
        canvas.pose().translate(x, y);
        canvas.pose().scale(size);
        canvas.picture(icon, 0, 0, 0, 0, 16, 16, 16, 16);
        canvas.pose().popMatrix();
    }

    /** Large print, or normal print where the word is too long for it. */
    private static void big(Canvas canvas, Font font, Component text, int middle, int y, int room) {
        int width = Part.widthOf(font, text);
        if (width * 2 > room) {
            small(canvas, font, text, middle, y + 4, room);
            return;
        }
        large(canvas, text.getVisualOrderText(), middle - width + 1, y);
    }

    private static void large(Canvas canvas, FormattedCharSequence text, int x, int y) {
        canvas.pose().pushMatrix();
        canvas.pose().translate(x, y);
        canvas.pose().scale(2);
        canvas.text(text, 0, 0, WHITE, true);
        canvas.pose().popMatrix();
    }

    private static void small(Canvas canvas, Font font, Component text, int middle, int y, int room) {
        Part.write(canvas, font, text, middle - Math.min(Part.widthOf(font, text), room) / 2, y, room, WHITE, true);
    }

    // ---- hands --------------------------------------------------------------------------

    @Override
    int signUnderHand(Row row) {
        if (handY < row.y + SIGN_Y || handY >= row.y + SIGN_Y + 22) return 0;
        for (int sign = -1; sign <= 1; sign += 2) {
            if (handX >= signX(row, sign) && handX < signX(row, sign) + 62) return sign;
        }
        return 0;
    }

    /** Leads to a page, or back home. */
    private final class Page extends Part {
        private final int target;

        Page(int target, int x, int y, int height) {
            super(x, y, 95, height);
            this.target = target;
        }

        @Override
        Component name() {
            return target == HOME ? CommonComponents.GUI_BACK : Setting.board(PAGES[target]);
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 1);
            turnTo(target);
        }
    }
}
