package com.npctranslator.ui;

import com.npctranslator.platform.Basics;
import net.minecraft.client.gui.Font;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** A place a hand can work: a switch, a dial, a socket, a line on a card. */
abstract class Part {

    final int x;
    final int y;
    final int width;
    final int height;

    Part(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    boolean contains(double px, double py) {
        return px >= x && py >= y && px < x + width && py < y + height;
    }

    /** Title of the note that appears beside the part, and what the narrator says. */
    abstract Component name();

    Component note() {
        return Component.empty();
    }

    /** @param direction 1 for a click or Enter, -1 for a right click */
    abstract void use(int direction);

    /** What turning it does: the mouse wheel, or the left and right arrow keys. False if it does not turn. */
    boolean turn(int direction) {
        return false;
    }

    static void sound(SoundEvent event, float pitch) {
        Basics.play(event, pitch, 0.35f);
    }

    /** Which sounds come in a holder differs between Minecraft versions. */
    static void sound(Holder<SoundEvent> event, float pitch) {
        sound(event.value(), pitch);
    }

    /** Arabic letters join when drawn, which changes their width. Measure what will be on screen. */
    static int widthOf(Font font, Component text) {
        return font.width(text.getVisualOrderText());
    }

    /** Breaks a text into lines that still fit once their letters have joined. */
    static List<FormattedCharSequence> wrap(Font font, Component text, int room) {
        List<FormattedCharSequence> lines = font.split(text, room);
        for (int tried = room - 6; tried > room / 2 && lines.stream().anyMatch(line -> font.width(line) > room); tried -= 6) {
            lines = font.split(text, tried);
        }
        return lines;
    }

    /** Writes a label and cuts it short if it would run off its place. The note always has the full name. */
    static void write(Canvas canvas, Font font, Component text, int x, int y, int room, int color, boolean shadow) {
        if (widthOf(font, text) <= room) {
            canvas.text(text, x, y, color, shadow);
            return;
        }
        FormattedText cut = FormattedText.composite(font.substrByWidth(text, Math.max(0, room - font.width(".."))), FormattedText.of("..", Style.EMPTY));
        canvas.text(Language.getInstance().getVisualOrder(cut), x, y, color, shadow);
    }

    static void center(Canvas canvas, Font font, Component text, int middle, int y, int room, int color) {
        write(canvas, font, text, middle - Math.min(widthOf(font, text), room) / 2, y, room, color, false);
    }
}
