package com.npctranslator.platform;

import com.npctranslator.ui.Canvas;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A screen drawn entirely by the mod, without vanilla widgets. */
public abstract class PaintedScreen extends Screen {

    protected PaintedScreen(Component title) {
        super(title);
    }

    protected abstract void paint(Canvas canvas, int mouseX, int mouseY);

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        paint(new GuiCanvas(graphics), graphics.mouseX(), graphics.mouseY());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
