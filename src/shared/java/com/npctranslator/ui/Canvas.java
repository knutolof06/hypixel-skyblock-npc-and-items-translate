package com.npctranslator.ui;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fStack;

/** The few drawing calls the mod needs. Minecraft renamed its own between 1.21.11 and 26.1. */
public interface Canvas {

    void fill(int x, int y, int width, int height, int argb);

    void picture(Identifier texture, int x, int y, int u, int v, int width, int height, int sheetWidth, int sheetHeight);

    void text(FormattedCharSequence text, int x, int y, int argb, boolean shadow);

    /** Everything drawn after this lies on top of everything before it. */
    void layer();

    Matrix3x2fStack pose();

    default void text(Component text, int x, int y, int argb, boolean shadow) {
        text(text.getVisualOrderText(), x, y, argb, shadow);
    }
}
