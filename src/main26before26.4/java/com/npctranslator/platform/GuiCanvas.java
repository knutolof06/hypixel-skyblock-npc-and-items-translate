package com.npctranslator.platform;

import com.npctranslator.ui.Canvas;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fStack;

import java.util.function.Consumer;

record GuiCanvas(GuiGraphicsExtractor graphics) implements Canvas {

    static HudElement hud(Consumer<Canvas> painter) {
        return (graphics, delta) -> painter.accept(new GuiCanvas(graphics));
    }

    @Override
    public void fill(int x, int y, int width, int height, int argb) {
        graphics.fill(x, y, x + width, y + height, argb);
    }

    @Override
    public void picture(Identifier texture, int x, int y, int u, int v, int width, int height, int sheetWidth, int sheetHeight) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, sheetWidth, sheetHeight);
    }

    @Override
    public void text(FormattedCharSequence text, int x, int y, int argb, boolean shadow) {
        graphics.text(Minecraft.getInstance().font, text, x, y, argb, shadow);
    }

    @Override
    public void layer() {
        graphics.nextStratum();
    }

    @Override
    public Matrix3x2fStack pose() {
        return graphics.pose();
    }
}
