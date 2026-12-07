package com.npctranslator.chatbubble;

import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.ui.Canvas;
import com.npctranslator.ui.Paper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** How a speech bubble looks in each design. Everything is painted upwards from the speaker's head. */
final class Balloon {

    private static final int STRIP = 11;
    private static final int POST = 12;

    private final Canvas canvas;
    private final Font font;
    private final Design design;
    private final int middle;
    private int bottom;

    Balloon(Canvas canvas, Font font, Design design, int headX, int headY) {
        this.canvas = canvas;
        this.font = font;
        this.design = design;
        this.middle = headX;
        this.bottom = headY;
    }

    private void fill(int x, int y, int width, int height, int rgb, float alpha) {
        canvas.fill(x, y, width, height, Paper.fade(rgb, alpha));
    }

    /** What the bubble hangs on. */
    void post(float alpha) {
        bottom -= POST;
        switch (design) {
            case PLAIN -> {
                for (int i = 0; i < 3; i++) fill(middle - 3 + i, bottom + i, 7 - i * 2, 1, 0x101010, alpha * 0.8f);
            }
            case LIST, NOTEPAD -> bottom += 6;
            case TILES -> {
                for (int i = 0; i < 6; i++) fill(middle - 6 + i, bottom + i, 13 - i * 2, 1, 0x16171A, alpha);
                for (int i = 0; i < 4; i++) fill(middle - 3 + i, bottom + i, 7 - i * 2, 1, 0xFFFFFF, alpha);
            }
            case SWITCHBOARD -> {
                // The wire kinks once, the way a bent one does.
                fill(middle, bottom, 1, 6, 0x2B2823, alpha);
                fill(middle + 1, bottom + 6, 1, 6, 0x2B2823, alpha);
            }
            case RADIO -> {
                fill(middle, bottom, 1, 9, 0xDCBB70, alpha);
                fill(middle + 1, bottom, 1, 9, 0x57401A, alpha);
                fill(middle - 1, bottom + 9, 4, 3, 0xB98F45, alpha);
            }
            case LOOM -> {
                fill(middle - 3, bottom, 1, 8, 0xEADFC4, alpha);
                fill(middle + 3, bottom, 1, 8, 0xEADFC4, alpha);
                fill(middle - 2, bottom + 8, 5, 1, 0xEADFC4, alpha);
            }
            case STATION -> {
                fill(middle - 1, bottom, 2, POST, 0x5C656D, alpha);
                fill(middle + 1, bottom, 1, POST, 0x16181A, alpha);
            }
            case CHART -> {
                for (int i = 0; i < POST; i += 4) fill(middle - i / 4 % 2, bottom + i, 2, 2, 0xA5301F, alpha);
            }
            case HANDHELD -> {
                for (int i = 0; i < 4; i++) {
                    fill(middle - 4 + i, bottom - 2 + i * 2, 9 - i * 2, 2, 0x1E2A1A, alpha);
                    if (i < 3) fill(middle - 3 + i, bottom - 2 + i * 2, 7 - i * 2, 2, 0xC3CC7A, alpha);
                }
            }
        }
    }

    /**
     * @param age  0 for the newest message, more for the ones pushed up by it
     * @param seed keeps the torn edges the same from frame to frame
     */
    void message(List<FormattedCharSequence> lines, float alpha, float age, int seed) {
        if (design == Design.SWITCHBOARD) {
            tape(lines, alpha, age, seed);
            return;
        }
        if (design == Design.LIST) {
            subtitles(lines, alpha);
            return;
        }
        int step = design == Design.STATION ? 12 : 10;
        int border = design == Design.STATION ? 0 : 6;
        int widest = lines.stream().mapToInt(font::width).max().orElse(0);
        int width = widest + 16;
        int height = lines.size() * step + border * 2 - (border > 0 ? 2 : 0);
        int x = middle - width / 2;
        int y = bottom - height;
        bottom = y - (design == Design.CHART ? 5 : 3);

        int ink = switch (design) {
            case PLAIN -> plain(x, y, width, height, alpha);
            case TILES -> tiles(x, y, width, height, alpha);
            case NOTEPAD -> notepad(x, y, width, height, alpha);
            case RADIO -> radio(x, y, width, height, alpha);
            case LOOM -> loom(x, y, width, height, alpha);
            case STATION -> station(x, y, width, lines.size(), alpha);
            case CHART -> chart(x, y, width, height, alpha);
            default -> handheld(x, y, width, height, alpha);
        };
        int at = y + (border > 0 ? border : 2);
        for (FormattedCharSequence line : lines) {
            canvas.text(line, x + 8, at, Paper.fade(ink, alpha), false);
            at += step;
        }
        if (design != Design.STATION) return;
        for (int i = 0; i < lines.size(); i++) fill(x, y + i * 12 + 5, width, 1, 0x0A0B0C, alpha * 0.5f);
    }

    private int plain(int x, int y, int width, int height, float alpha) {
        fill(x + 1, y - 1, width - 2, height + 1, 0x101010, alpha * 0.8f);
        fill(x, y, 1, height - 1, 0x101010, alpha * 0.8f);
        fill(x + width - 1, y, 1, height - 1, 0x101010, alpha * 0.8f);
        return 0xFFFFFF;
    }

    /** Only a shade behind each line, like the game's own name tags. */
    private void subtitles(List<FormattedCharSequence> lines, float alpha) {
        for (int i = lines.size() - 1; i >= 0; i--) {
            int width = font.width(lines.get(i)) + 5;
            bottom -= 10;
            fill(middle - width / 2, bottom, width, 10, 0x000000, alpha * 0.6f);
            canvas.text(lines.get(i), middle - width / 2 + 3, bottom + 1, Paper.fade(0xFFFFFF, alpha), false);
        }
        bottom -= 3;
    }

    private int tiles(int x, int y, int width, int height, float alpha) {
        fill(x, y - 1, width, height + 2, 0x16171A, alpha);
        fill(x + 2, y + 1, width - 4, height - 2, 0xFFFFFF, alpha);
        return 0x16171A;
    }

    /** A sticky note with one corner curling up. */
    private int notepad(int x, int y, int width, int height, float alpha) {
        fill(x + 1, y + height, width - 8, 1, 0x000000, alpha * 0.3f);
        fill(x, y, width, height - 6, 0xFFF0A0, alpha);
        fill(x, y, width, 3, 0xF2DE80, alpha);
        for (int i = 0; i < 6; i++) {
            fill(x, y + height - 6 + i, width - 1 - i, 1, 0xFFF0A0, alpha);
            fill(x + width - 7, y + height - 6 + i, 6 - i, 1, 0xCDB552, alpha);
        }
        return 0x33363B;
    }

    /** Strips of ticker tape, one per line, none of them quite straight above the other. */
    private void tape(List<FormattedCharSequence> lines, float alpha, float age, int seed) {
        for (int i = lines.size() - 1; i >= 0; i--) {
            int width = font.width(lines.get(i)) + 10;
            int x = middle - width / 2 + Math.floorMod(seed * 7 + i * 5, 5) - 2;
            bottom -= STRIP + 1;
            Paper.strip(canvas, x, bottom, width, STRIP, seed + i * 13, alpha, age);
            canvas.text(lines.get(i), x + 5, bottom + 2, Paper.fade(0x3B3229, alpha), false);
        }
        bottom -= 2;
    }

    /** Lit glass in a walnut frame, with the marks of the dial along the top. */
    private int radio(int x, int y, int width, int height, float alpha) {
        fill(x - 1, y - 2, width + 2, height + 4, 0x3A1F0E, alpha);
        fill(x - 2, y - 1, width + 4, height + 2, 0x3A1F0E, alpha);
        fill(x - 1, y - 1, width + 2, 1, 0x8A5A32, alpha);
        fill(x, y, width, height, 0xF2D695, alpha);
        fill(x, y + height - 2, width, 2, 0xE3BC6E, alpha);
        for (int i = 4; i < width - 2; i += 5) fill(x + i, y, 1, i % 25 == 4 ? 4 : 2, 0xA67C3E, alpha);
        return 0x4B2A14;
    }

    /** A woven strip: teeth above and below, fringe at both ends. */
    private int loom(int x, int y, int width, int height, float alpha) {
        fill(x, y, width, height, 0x8A2E25, alpha);
        for (int edge : new int[]{y, y + height - 3}) {
            fill(x, edge, width, 3, 0x33251D, alpha);
            for (int i = 0; i < width - 4; i += 6) {
                fill(x + i + 2, edge, 1, 1, 0xCF9A3A, alpha);
                fill(x + i + 1, edge + 1, 3, 1, 0xCF9A3A, alpha);
                fill(x + i, edge + 2, 5, 1, 0xEADFC4, alpha);
            }
        }
        for (int i = 1; i < height; i += 2) {
            int length = 3 + i * 7 % 3;
            fill(x - length, y + i, length, 1, 0xEADFC4, alpha);
            fill(x + width, y + i, 3 + i * 5 % 3, 1, 0xEADFC4, alpha);
        }
        return 0xF3EAD0;
    }

    private int station(int x, int y, int width, int lines, float alpha) {
        fill(x - 2, y - 2, width + 4, lines * 12 + 3, 0x0E0F11, alpha);
        for (int i = 0; i < lines; i++) {
            fill(x, y + i * 12, width, 11, 0x2B2F33, alpha);
            fill(x, y + i * 12, width, 1, 0x3A4046, alpha);
            fill(x, y + i * 12 + 6, width, 5, 0x24282B, alpha);
        }
        return 0xEEF0EA;
    }

    /** Parchment, rolled up at both ends. */
    private int chart(int x, int y, int width, int height, float alpha) {
        fill(x, y, width, height, 0x3A2A1B, alpha);
        fill(x, y + 1, width, height - 2, 0xEFE0B8, alpha);
        for (int roll : new int[]{x - 3, x + width - 2}) {
            fill(roll, y - 2, 5, height + 4, 0x3A2A1B, alpha);
            fill(roll + 1, y - 1, 2, height + 2, 0xE3D0A0, alpha);
            fill(roll + 3, y - 1, 1, height + 2, 0xA3875A, alpha);
        }
        return 0x3A2A1B;
    }

    private int handheld(int x, int y, int width, int height, float alpha) {
        fill(x - 1, y, width + 2, height, 0x1E2A1A, alpha);
        fill(x, y + 1, width, height - 2, 0xC3CC7A, alpha);
        fill(x + 1, y + 2, width - 2, height - 4, 0x8FA050, alpha);
        fill(x + 2, y + 3, width - 4, height - 6, 0xC3CC7A, alpha);
        return 0x1E2A1A;
    }

    /** The original in small print, under its translation and in the colours of the name plate. */
    void caption(String original, int room, float alpha) {
        int pixels = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        // Two screen pixels per dot are the least that can be read.
        float size = Math.min(1, Math.max(2, (pixels + 1) / 2) / (float) pixels);
        List<FormattedCharSequence> lines = font.split(FormattedText.of(original), (int) (room / size));
        int widest = lines.stream().mapToInt(font::width).max().orElse(0);
        int width = (int) Math.ceil(widest * size) + 6;
        int height = (int) Math.ceil(lines.size() * 10 * size) + 3;
        bottom -= height;
        fill(middle - width / 2, bottom, width, height, plate()[0], alpha * 0.9f);
        canvas.pose().pushMatrix();
        canvas.pose().translate(middle - width / 2 + 3, bottom + 2);
        canvas.pose().scale(size);
        for (int i = 0; i < lines.size(); i++) canvas.text(lines.get(i), 0, i * 10, Paper.fade(plate()[3], alpha), false);
        canvas.pose().popMatrix();
        bottom -= design == Design.TILES || design == Design.RADIO || design == Design.CHART ? 3 : 1;
    }

    /** Face, upper edge, lower edge and ink of the name plate. */
    private int[] plate() {
        return switch (design) {
            case PLAIN -> new int[]{0x101010, 0x101010, 0x101010, 0xFFD24A};
            case LIST -> new int[]{0x1D1E21, 0x1D1E21, 0x1D1E21, 0x8FD17A};
            case TILES -> new int[]{0x157788, 0x157788, 0x16171A, 0xFFFFFF};
            case NOTEPAD -> new int[]{0x2B4A9B, 0x2B4A9B, 0x1C3270, 0xFFFFFF};
            case SWITCHBOARD -> new int[]{0x8E2C22, 0xB0392D, 0x5E1A13, 0xF7F0DC};
            case RADIO -> new int[]{0xB98F45, 0xF6E3AB, 0x57401A, 0x3A2408};
            case LOOM -> new int[]{0x2C4168, 0x3B6A94, 0x182439, 0xF3EAD0};
            case STATION -> new int[]{0x1D4E89, 0x2C63A3, 0x0F2A4B, 0xEEF0EA};
            case CHART -> new int[]{0xA5301F, 0xC2452F, 0x7A2015, 0xF6EFDB};
            case HANDHELD -> new int[]{0x1E2A1A, 0x1E2A1A, 0x1E2A1A, 0xC3CC7A};
        };
    }

    void name(FormattedCharSequence name, float alpha) {
        int[] colors = plate();
        int width = font.width(name) + 8;
        int x = middle - width / 2 - 6;
        bottom -= design == Design.SWITCHBOARD ? STRIP - 1 : STRIP - 2;
        fill(x, bottom, width, STRIP, colors[0], alpha);
        fill(x, bottom, width, 1, colors[1], alpha);
        fill(x, bottom + STRIP - 1, width, 1, colors[2], alpha);
        canvas.text(name, x + 4, bottom + 2, Paper.fade(colors[3], alpha), false);
    }
}
