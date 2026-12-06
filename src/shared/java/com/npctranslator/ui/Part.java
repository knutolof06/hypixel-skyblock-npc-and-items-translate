package com.npctranslator.ui;

import com.npctranslator.NPCTranslatorClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Something on the board a hand can work: a switch, a dial, a socket, a line on a card. */
abstract class Part {

    static final Identifier PARTS = Identifier.fromNamespaceAndPath(NPCTranslatorClient.MOD_ID, "textures/gui/parts.png");
    static final int LABEL = 0xFFF3EBD3;
    static final int VALUE = 0xFFFFD98A;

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

    abstract void draw(Canvas canvas, Font font, boolean held);

    /** @param direction 1 for a click or Enter, -1 for a right click or the left arrow */
    abstract void use(int direction);

    static void sprite(Canvas canvas, int x, int y, int u, int v, int width, int height) {
        canvas.picture(PARTS, x, y, u, v, width, height, 128, 128);
    }

    static void sound(SoundEvent event, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, 0.35f));
    }

    /** Arabic letters join when drawn, which changes their width. Measure what will be on screen. */
    static int widthOf(Font font, Component text) {
        return font.width(text.getVisualOrderText());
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
}
