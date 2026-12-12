package com.npctranslator.text;

import com.npctranslator.platform.Basics;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Optional;

/** Converts between styled text and the section-sign codes the engines are asked to keep. */
public final class ColorCodes {

    private static final String CODES = "0123456789abcdef";
    private static final ChatFormatting[] COLORS = {
            ChatFormatting.BLACK, ChatFormatting.DARK_BLUE, ChatFormatting.DARK_GREEN, ChatFormatting.DARK_AQUA,
            ChatFormatting.DARK_RED, ChatFormatting.DARK_PURPLE, ChatFormatting.GOLD, ChatFormatting.GRAY,
            ChatFormatting.DARK_GRAY, ChatFormatting.BLUE, ChatFormatting.GREEN, ChatFormatting.AQUA,
            ChatFormatting.RED, ChatFormatting.LIGHT_PURPLE, ChatFormatting.YELLOW, ChatFormatting.WHITE
    };
    private static final int[] RGB = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
    };

    private ColorCodes() {
    }

    public static String write(Component text) {
        StringBuilder out = new StringBuilder();
        String[] current = {""};
        Basics.visit(text, (style, string) -> {
            if (!string.isEmpty()) {
                String codes = codes(style);
                if (!codes.equals(current[0])) {
                    // A colour code clears bold and the rest by itself.
                    if (style.getColor() == null && !current[0].isEmpty()) out.append("§r");
                    out.append(codes);
                    current[0] = codes;
                }
                out.append(string);
            }
            return Optional.empty();
        });
        return out.toString();
    }

    private static String codes(Style style) {
        StringBuilder out = new StringBuilder();
        if (style.getColor() != null) out.append('§').append(CODES.charAt(nearest(style.getColor().getValue())));
        if (style.isObfuscated()) out.append("§k");
        if (style.isBold()) out.append("§l");
        if (style.isStrikethrough()) out.append("§m");
        if (style.isUnderlined()) out.append("§n");
        if (style.isItalic()) out.append("§o");
        return out.toString();
    }

    /** Custom RGB colours have no code of their own and take the closest of the sixteen. */
    static int nearest(int rgb) {
        int best = 0;
        int bestDistance = Integer.MAX_VALUE;
        for (int i = 0; i < RGB.length; i++) {
            int r = (rgb >> 16 & 255) - (RGB[i] >> 16 & 255);
            int g = (rgb >> 8 & 255) - (RGB[i] >> 8 & 255);
            int b = (rgb & 255) - (RGB[i] & 255);
            int distance = r * r + g * g + b * b;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    public static MutableComponent read(String coded) {
        MutableComponent result = Component.empty();
        StringBuilder run = new StringBuilder();
        Style style = Style.EMPTY;
        for (int i = 0; i < coded.length(); i++) {
            char c = coded.charAt(i);
            if (c != '§' || i + 1 == coded.length()) {
                run.append(c);
                continue;
            }
            if (!run.isEmpty()) {
                result.append(Component.literal(run.toString()).withStyle(style));
                run.setLength(0);
            }
            style = apply(style, Character.toLowerCase(coded.charAt(++i)));
        }
        if (!run.isEmpty()) result.append(Component.literal(run.toString()).withStyle(style));
        return result;
    }

    private static Style apply(Style style, char code) {
        int color = CODES.indexOf(code);
        if (color >= 0) return Style.EMPTY.withColor(COLORS[color]);
        return switch (code) {
            case 'k' -> style.withObfuscated(true);
            case 'l' -> style.withBold(true);
            case 'm' -> style.withStrikethrough(true);
            case 'n' -> style.withUnderlined(true);
            case 'o' -> style.withItalic(true);
            case 'r' -> Style.EMPTY;
            default -> style;
        };
    }
}
