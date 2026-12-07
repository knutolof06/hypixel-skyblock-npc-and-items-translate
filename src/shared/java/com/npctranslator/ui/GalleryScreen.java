package com.npctranslator.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.platform.Game;
import com.npctranslator.platform.PaintedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.Locale;

/** All boards side by side, small but alive. The player picks one. */
public final class GalleryScreen extends PaintedScreen {

    private static final Design[] DESIGNS = Design.values();
    private static final int GAP = 6;
    private static final int TOP = 30;
    private static final int LABEL = 15;

    private final Screen parent;
    private int columns = 4;
    /** The wall, in units as large as the pixels of an open board. */
    private float zoom = 1;
    private int wide;
    private int high;
    private float scale;
    private float raised;
    private final Desk[] desks = new Desk[DESIGNS.length];
    private final float[] lifted = new float[DESIGNS.length];
    private int selected = -1;
    private int lastMouseX = -1;
    private int lastMouseY = -1;
    private long lastFrame;

    public GalleryScreen(Screen parent) {
        super(Component.translatable("npctranslator.design.title"));
        this.parent = parent;
        for (int i = 0; i < desks.length; i++) desks[i] = Desk.create(DESIGNS[i], null);
    }

    private static Component nameOf(int index) {
        return Component.translatable("npctranslator.design." + DESIGNS[index].name().toLowerCase(Locale.ROOT));
    }

    // ---- the wall they hang on ----------------------------------------------------------

    /** Takes as many columns as make the pictures largest in this window. */
    @Override
    protected void init() {
        zoom = Math.max(1, Desk.scale(minecraft.getWindow()));
        wide = (int) (width / zoom);
        high = (int) (height / zoom);
        scale = 0;
        for (int tried = 2; tried <= 4; tried++) {
            float byWidth = (wide - GAP * (tried + 1)) / (float) tried / Desk.WIDTH;
            float byHeight = ((high - TOP) / (float) rows(tried) - LABEL - GAP) / Desk.HEIGHT;
            float fits = Math.min(1, Math.min(byWidth, byHeight));
            if (fits <= scale) continue;
            scale = fits;
            columns = tried;
        }
        raised = Math.min(1, Math.max(scale * 1.25f, 0.45f));
    }

    private static int rows(int columns) {
        return (DESIGNS.length + columns - 1) / columns;
    }

    private float cellX(int index) {
        float cell = Desk.WIDTH * scale + GAP;
        int inRow = Math.min(columns, DESIGNS.length - index / columns * columns);
        return (wide - cell * inRow + GAP) / 2 + index % columns * cell;
    }

    private float cellY(int index) {
        float cell = Desk.HEIGHT * scale + LABEL + GAP;
        return TOP + (high - TOP - cell * rows(columns)) / 2 + index / columns * cell;
    }

    private int cellAt(double x, double y) {
        float w = Desk.WIDTH * scale;
        float h = Desk.HEIGHT * scale + LABEL;
        for (int i = 0; i < desks.length; i++) {
            if (x >= cellX(i) && y >= cellY(i) && x < cellX(i) + w && y < cellY(i) + h) return i;
        }
        return -1;
    }

    @Override
    protected void paint(Canvas canvas, int mouseX, int mouseY) {
        long now = System.nanoTime();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        // A resting mouse does not take the choice away from the keyboard.
        if (mouseX != lastMouseX || mouseY != lastMouseY) selected = cellAt(mouseX / zoom, mouseY / zoom);
        lastMouseX = mouseX;
        lastMouseY = mouseY;

        canvas.pose().pushMatrix();
        canvas.pose().scale(zoom);
        strip(canvas, title, wide / 2, 5, true);
        Component hint = Component.translatable("npctranslator.design.hint");
        canvas.text(hint, (wide - Part.widthOf(font, hint)) / 2, 19, 0xFFE6DDC4, true);
        for (int i = 0; i < desks.length; i++) {
            lifted[i] = Math.clamp(lifted[i] + (i == selected ? seconds : -seconds) * 7, 0, 1);
            if (i != selected) drawDesk(canvas, i, seconds);
        }
        if (selected >= 0) {
            canvas.layer();
            drawDesk(canvas, selected, seconds);
        }
        canvas.pose().popMatrix();
    }

    /** The one under the hand comes a little closer. */
    private void drawDesk(Canvas canvas, int index, float seconds) {
        float size = scale + (raised - scale) * lifted[index];
        float w = Desk.WIDTH * size;
        float h = Desk.HEIGHT * size;
        float x = Math.clamp(cellX(index) - Desk.WIDTH * (size - scale) / 2, 2, Math.max(2, wide - w - 2));
        float y = Math.clamp(cellY(index) - Desk.HEIGHT * (size - scale) / 2, 2, Math.max(2, high - h - LABEL));
        canvas.pose().pushMatrix();
        canvas.pose().translate(Math.round(x), Math.round(y));
        canvas.pose().scale(size);
        desks[index].drawBoard(canvas, font, seconds);
        canvas.pose().popMatrix();
        strip(canvas, nameOf(index), Math.round(x + w / 2), Math.round(y + h) + 2, DESIGNS[index] == ModConfig.INSTANCE.design);
    }

    /** @param red for the heading and the board in use */
    private void strip(Canvas canvas, Component text, int middle, int y, boolean red) {
        int w = Part.widthOf(font, text) + 10;
        Paper.strip(canvas, middle - w / 2, y, w, 11, text.getString().hashCode(), 1, 0);
        canvas.text(text, middle - w / 2 + 5, y + 2, red ? 0xFFA63326 : 0xFF3B3229, false);
    }

    // ---- choosing -----------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int cell = cellAt(event.x() / zoom, event.y() / zoom);
        if (cell < 0 || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        choose(cell);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isCycleFocus()) move(event.hasShiftDown() ? -1 : 1);
        else if (event.isLeft() || event.isRight()) move(event.isRight() ? 1 : -1);
        else if (event.isUp() || event.isDown()) move(event.isDown() ? columns : -columns);
        else if (selected >= 0 && event.isSelection()) choose(selected);
        else return super.keyPressed(event);
        return true;
    }

    private void move(int by) {
        selected = selected < 0 ? 0 : Math.floorMod(selected + by, desks.length);
        minecraft.getNarrator().saySystemNow(nameOf(selected));
    }

    private void choose(int index) {
        Part.sound(SoundEvents.BOOK_PAGE_TURN, 1.2f);
        ModConfig.INSTANCE.design = DESIGNS[index];
        ModConfig.save();
        Game.setScreen(Desk.open(parent));
    }

    /** Leaving without a choice is a choice too: the question is not asked again. */
    @Override
    public void onClose() {
        if (ModConfig.INSTANCE.design != null) {
            Game.setScreen(Desk.open(parent));
            return;
        }
        ModConfig.INSTANCE.design = DESIGNS[0];
        ModConfig.save();
        Game.setScreen(parent);
    }
}
