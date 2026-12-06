package com.npctranslator.ui;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.platform.Game;
import com.npctranslator.platform.PaintedScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** A telegram that arrives on the first join: ticker tape pasted on a form. */
public final class WelcomeScreen extends PaintedScreen {

    private static final Identifier FORM = Identifier.fromNamespaceAndPath(NPCTranslatorClient.MOD_ID, "textures/gui/telegram.png");
    private static final int WIDTH = 236;
    private static final int HEIGHT = 172;
    private static final int TAPE_ROOM = 196;

    private final List<Part> parts = new ArrayList<>();
    private Part focused;

    public WelcomeScreen() {
        super(Component.literal("NPC Translator"));
    }

    @Override
    protected void init() {
        parts.clear();
        focused = null;
        addStamp("open", 14, 138, () -> {
            remember();
            Game.setScreen(new SwitchboardScreen(null));
        });
        addStamp("later", 14, 153, this::onClose);
        Part later = parts.get(1);
        addStamp("never", later.x + later.width + 6, 153, () -> {
            remember();
            onClose();
        });
    }

    private void addStamp(String key, int x, int y, Runnable action) {
        Component label = Component.translatable("npctranslator.welcome." + key);
        parts.add(new Card.Stamp(x, y, Math.min(Part.widthOf(font, label) + 10, WIDTH - 10 - x), label, action));
    }

    private static void remember() {
        ModConfig.INSTANCE.hasSeenWelcomeScreen = true;
        ModConfig.save();
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    @Override
    protected void paint(Canvas canvas, int mouseX, int mouseY) {
        canvas.pose().pushMatrix();
        canvas.pose().translate(left(), top());
        canvas.fill(3, 4, WIDTH, HEIGHT, 0x50000000);
        canvas.picture(FORM, 0, 0, 0, 0, WIDTH, HEIGHT, 256, 256);
        canvas.text(title, 12, 15, 0xFF3F5A4E, false);

        Component button = Component.translatable("npctranslator.button");
        Component itemKey = NPCTranslatorClient.itemKeys.get(TranslationProvider.GOOGLE).getTranslatedKeyMessage();
        Component menuKey = NPCTranslatorClient.menuKey.getTranslatedKeyMessage();
        int y = 46;
        int strip = 0;
        for (Component line : List.of(Component.translatable("npctranslator.welcome.line1"),
                Component.translatable("npctranslator.welcome.line2", button, itemKey),
                Component.translatable("npctranslator.welcome.line3", menuKey))) {
            for (FormattedCharSequence row : font.split(line, TAPE_ROOM)) {
                int x = 14 + strip * 7 % 4;
                Paper.strip(canvas, x, y, font.width(row) + 8, 11, strip * 17 + 3, 1, 0);
                canvas.text(row, x + 4, y + 2, Paper.INK, false);
                y += 12;
                strip++;
            }
        }
        for (Part part : parts) {
            part.draw(canvas, font, part == focused || part.contains(mouseX - left(), mouseY - top()));
        }
        canvas.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        for (Part part : parts) {
            if (!part.contains(event.x() - left(), event.y() - top())) continue;
            part.use(1);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isCycleFocus()) {
            int at = focused == null && event.hasShiftDown() ? 0 : parts.indexOf(focused);
            focused = parts.get(Math.floorMod(at + (event.hasShiftDown() ? -1 : 1), parts.size()));
            minecraft.getNarrator().saySystemNow(focused.name());
            return true;
        }
        if (focused != null && event.isSelection()) {
            focused.use(1);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Game.setScreen(null);
    }
}
