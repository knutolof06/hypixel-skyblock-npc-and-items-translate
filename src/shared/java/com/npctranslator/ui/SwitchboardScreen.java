package com.npctranslator.ui;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.platform.Game;
import com.npctranslator.platform.PaintedScreen;
import com.npctranslator.speech.Speech;
import com.npctranslator.translate.TranslationDictionary;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The settings, as a manual telephone exchange. Five engines are five lines. The red cord carries
 * chat to one of them; a yellow cord per line carries item translation.
 */
public final class SwitchboardScreen extends PaintedScreen {

    private static final Identifier BOARD = Identifier.fromNamespaceAndPath(NPCTranslatorClient.MOD_ID, "textures/gui/board.png");
    private static final int WIDTH = 404;
    private static final int HEIGHT = 230;
    private static final TranslationProvider[] LINES = TranslationProvider.values();

    private static final int CARD_X = (WIDTH - Card.WIDTH) / 2;
    private static final int CARD_Y = 32;
    private static final int CHAT_JACK_Y = 82;
    private static final int ITEM_JACK_Y = 105;
    private static final int HOLE_Y = 138;
    private static final int CHAT_HOLE_X = 28;
    private static final long NOTE_DELAY_MS = 350;

    private final Screen parent;
    private final List<Part> board = new ArrayList<>();
    private final Plug chatPlug = new Plug(16);
    private final Plug[] itemPlugs = new Plug[LINES.length];

    private Card card;
    private float cardRise;
    private Part hovered;
    private long hoveredSince;
    private Part held;
    private Part focused;
    private boolean carrying;
    private boolean carried;
    private double scrolled;
    private double handX;
    private double handY;
    private long lastFrame;

    public SwitchboardScreen(Screen parent) {
        super(Component.literal("NPC Translator"));
        this.parent = parent;
        for (int i = 0; i < LINES.length; i++) itemPlugs[i] = new Plug(12);
        fitOut();
        chatPlug.jumpTo(CHAT_HOLE_X, HOLE_Y, jackX(chatLine()), CHAT_JACK_Y);
        for (int i = 0; i < LINES.length; i++) {
            boolean in = ModConfig.INSTANCE.itemEnabled(LINES[i]);
            itemPlugs[i].jumpTo(holeX(i), HOLE_Y, in ? jackX(i) : holeX(i), in ? ITEM_JACK_Y : HOLE_Y);
        }
    }

    private static int stripX(int line) {
        return 14 + line * 65;
    }

    private static int jackX(int line) {
        return stripX(line) + 36;
    }

    private static int holeX(int line) {
        return stripX(line) + 50;
    }

    private static int chatLine() {
        return ModConfig.INSTANCE.chatTranslationProvider.ordinal();
    }

    // ---- fitting out the board ----------------------------------------------------------

    private void fitOut() {
        ModConfig config = ModConfig.INSTANCE;
        board.add(new LanguageWindow());
        for (int i = 0; i < LINES.length; i++) board.add(new NamePlate(i));
        for (int i = 0; i < LINES.length; i++) board.add(new ChatJack(i));
        for (int i = 0; i < LINES.length; i++) board.add(new ItemJack(i));
        board.add(new MainSwitch());

        int x = wellX(0);
        board.add(new Controls.Toggle(x, row(0), "autoTranslateChat", Controls.board("auto"), () -> config.autoTranslateChat, on -> config.autoTranslateChat = on));
        board.add(new Controls.Toggle(x, row(1), "onlyTranslateNpcChat", Controls.board("npc_only"), () -> config.onlyTranslateNpcChat, on -> config.onlyTranslateNpcChat = on));
        board.add(new Controls.Toggle(x, row(2), "showTranslateButton", Controls.board("button"), () -> config.showTranslateButton, on -> config.showTranslateButton = on));
        board.add(new Controls.Dial(x, row(3), "buttonPosition", null, 0, 1, 1,
                () -> config.buttonPosition.ordinal(), v -> config.buttonPosition = ModConfig.ButtonPosition.values()[(int) Math.round(v)],
                v -> Controls.board(Math.round(v) == 0 ? "button_start" : "button_end")));

        x = wellX(1);
        board.add(new Controls.Toggle(x, row(0), "autoTranslateItems", Controls.board("auto"), () -> config.autoTranslateItems, on -> config.autoTranslateItems = on));
        board.add(new Controls.Toggle(x, row(1), "autoFallbackOnLimit", Controls.board("spare"), () -> config.autoFallbackOnLimit, on -> config.autoFallbackOnLimit = on));
        board.add(new Controls.Push(x, row(2), Controls.board("keys"), Component.translatable("npctranslator.config.keybinds.name"),
                () -> Component.translatable("npctranslator.config.keybinds.desc"), () -> "", () -> Game.setScreen(new KeyBindsScreen(this, minecraft.options))));
        board.add(new Controls.Push(x, row(3), Controls.board("forget"), Component.translatable("npctranslator.option.clearDict"),
                () -> Component.translatable("npctranslator.board.forget.note", TranslationDictionary.size()),
                () -> String.valueOf(TranslationDictionary.size()), NPCTranslatorClient::forgetTranslations));

        x = wellX(2);
        board.add(new Controls.Toggle(x, row(0), "enableTts", Controls.board("on"), () -> config.enableTts, on -> {
            config.enableTts = on;
            if (!on) Speech.stop();
        }));
        board.add(new Controls.Dial(x, row(1), "ttsMode", null, 0, 2, 1,
                () -> config.ttsMode.ordinal(), v -> config.ttsMode = ModConfig.TtsMode.values()[(int) Math.round(v)],
                v -> Controls.board(List.of("npc_only", "voice_all", "voice_translated").get((int) Math.round(v)))));
        board.add(new Controls.Dial(x, row(2), "ttsSpeed", Controls.board("speed"), 0.25, 2, 0.25, () -> config.ttsSpeed, v -> config.ttsSpeed = (float) v, SwitchboardScreen::times));
        board.add(new Controls.Dial(x, row(3), "ttsPitch", Controls.board("pitch"), 0.6, 1.4, 0.05, () -> config.ttsPitch, v -> config.ttsPitch = (float) v, SwitchboardScreen::times));

        x = wellX(3);
        board.add(new Controls.Toggle(x, row(0), "enableChatBubbles", Controls.board("on"), () -> config.enableChatBubbles, on -> config.enableChatBubbles = on));
        board.add(new Controls.Toggle(x, row(1), "chatBubbleNpcOnly", Controls.board("npc_only"), () -> config.chatBubbleNpcOnly, on -> config.chatBubbleNpcOnly = on));
        board.add(new Controls.Dial(x, row(2), "chatBubbleDuration", Controls.board("time"), 3, 15, 1,
                () -> config.chatBubbleDuration, v -> config.chatBubbleDuration = (int) Math.round(v), v -> Component.literal(Math.round(v) + "s")));
        board.add(new Controls.Dial(x, row(3), "chatBubbleMaxDistance", Controls.board("range"), 6, 32, 2,
                () -> config.chatBubbleMaxDistance, v -> config.chatBubbleMaxDistance = (int) Math.round(v), v -> Component.literal(Math.round(v) + "m")));
    }

    private static int wellX(int well) {
        return 15 + well * 96;
    }

    private static int row(int row) {
        return 162 + row * 14;
    }

    private static Component times(double value) {
        return Component.literal(String.format(Locale.ROOT, "%.2f", value));
    }

    // ---- drawing ------------------------------------------------------------------------

    private float scale() {
        return Math.min(1f, Math.min(width / (float) WIDTH, height / (float) HEIGHT));
    }

    private int left() {
        return Math.round((width - WIDTH * scale()) / 2);
    }

    private int top() {
        return Math.round((height - HEIGHT * scale()) / 2);
    }

    private void moveHand(double screenX, double screenY) {
        handX = (screenX - left()) / scale();
        handY = (screenY - top()) / scale();
    }

    @Override
    protected void paint(Canvas canvas, int mouseX, int mouseY) {
        long now = System.nanoTime();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        moveHand(mouseX, mouseY);
        Part under = partUnderHand();
        if (under != hovered) {
            hovered = under;
            hoveredSince = System.currentTimeMillis();
        }

        canvas.pose().pushMatrix();
        canvas.pose().translate(left(), top());
        canvas.pose().scale(scale());
        canvas.picture(BOARD, 0, 0, 0, 0, WIDTH, HEIGHT, 512, 256);
        drawPrint(canvas);
        for (Part part : board) part.draw(canvas, font, part == held);
        drawCords(canvas, seconds);
        if (focused != null && card == null) outline(canvas, focused, 0xFFF7F0DC);

        if (card != null) {
            cardRise = Math.min(1, cardRise + seconds * 6);
            float left = 1 - cardRise;
            canvas.layer();
            canvas.fill(0, 0, WIDTH, HEIGHT, (int) (cardRise * 0x58) << 24);
            canvas.pose().pushMatrix();
            canvas.pose().translate(CARD_X, CARD_Y + Math.round(left * left * 150));
            card.draw(canvas, font);
            for (Part part : card.parts) part.draw(canvas, font, part == held);
            if (focused != null) outline(canvas, focused, Paper.INK);
            canvas.pose().popMatrix();
        }
        canvas.pose().popMatrix();
        drawNote(canvas, mouseX, mouseY);
    }

    private void drawPrint(Canvas canvas) {
        // Stamped into the brass: a dark letter with a lit lower edge.
        int nameX = 73 - font.width(title) / 2;
        canvas.text(title, nameX, 20, 0xFFEFD58A, false);
        canvas.text(title, nameX, 19, 0xFF4E3913, false);

        String[] wells = {"chat", "item", "voice", "bubble"};
        int[] tapeX = {16, 115, 209, 309};
        int[] tapeRoom = {58, 52, 56, 50};
        for (int i = 0; i < 4; i++) {
            Part.write(canvas, font, Controls.board(wells[i]), tapeX[i] + 4, 151, tapeRoom[i], Paper.INK, false);
        }
        for (int i = 0; i < LINES.length; i++) {
            KeyMapping key = NPCTranslatorClient.itemKeys.get(LINES[i]);
            if (key.isUnbound()) continue;
            Component name = keyName(key);
            int room = Math.min(Part.widthOf(font, name), 30);
            Paper.strip(canvas, holeX(i) + 9, 133 + i % 2, room + 5, 10, i * 11, 1, 0.3f);
            Part.write(canvas, font, name, holeX(i) + 12, 134 + i % 2, room, Paper.INK, false);
        }
    }

    private static Component keyName(KeyMapping key) {
        return Component.literal(key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT));
    }

    private void drawCords(Canvas canvas, float seconds) {
        for (int i = 0; i < LINES.length; i++) {
            boolean in = ModConfig.INSTANCE.itemEnabled(LINES[i]);
            itemPlugs[i].moveTo(in ? jackX(i) : holeX(i), in ? ITEM_JACK_Y : HOLE_Y, seconds);
            itemPlugs[i].draw(canvas, seconds, 0xFFCF9D2C, 0xFFEBC25A, 0xFF8A6414, 1);
        }
        if (carrying) chatPlug.holdAt((float) handX, (float) handY);
        else chatPlug.moveTo(jackX(chatLine()), CHAT_JACK_Y, seconds);
        chatPlug.draw(canvas, seconds, 0xFFB0392D, 0xFFD65C47, 0xFF74211A, 0);
    }

    private static void outline(Canvas canvas, Part part, int color) {
        for (int i = 0; i < part.width + 2; i += 3) {
            canvas.fill(part.x - 1 + i, part.y - 1, 2, 1, color);
            canvas.fill(part.x - 1 + i, part.y + part.height, 2, 1, color);
        }
        for (int i = 0; i < part.height; i += 3) {
            canvas.fill(part.x - 1, part.y + i, 1, 2, color);
            canvas.fill(part.x + part.width, part.y + i, 1, 2, color);
        }
    }

    private void drawNote(Canvas canvas, int mouseX, int mouseY) {
        boolean byHand = hovered != null && System.currentTimeMillis() - hoveredSince > NOTE_DELAY_MS;
        Part part = byHand ? hovered : focused;
        if (part == null || carrying) return;
        Component note = part.note();
        boolean cutShort = part instanceof Card.Choice choice && choice.isCutShort(font);
        if (note.getString().isEmpty() && card != null && !cutShort) return;

        List<FormattedCharSequence> heading = font.split(part.name(), 150);
        List<FormattedCharSequence> body = note.getString().isEmpty() ? List.of() : font.split(note, 150);
        int widest = 0;
        for (FormattedCharSequence line : heading) widest = Math.max(widest, font.width(line));
        for (FormattedCharSequence line : body) widest = Math.max(widest, font.width(line));
        int w = widest + 12;
        int h = (heading.size() + body.size()) * 10 + 8;

        int partX = part.x + (card == null ? 0 : CARD_X);
        int partY = part.y + (card == null ? 0 : CARD_Y);
        int wantedX = byHand ? mouseX + 10 : left() + Math.round(partX * scale());
        int below = byHand ? mouseY + 12 : top() + Math.round((partY + part.height + 4) * scale());
        int above = (byHand ? mouseY - 6 : top() + Math.round((partY - 4) * scale())) - h;
        int x = Math.clamp(wantedX, 2, Math.max(2, width - w - 2));
        int y = below + h + 2 > height ? Math.max(2, above) : below;

        canvas.layer();
        canvas.fill(x + 2, y + 3, w, h, 0x60000000);
        canvas.fill(x - 1, y - 1, w + 2, h + 2, 0xFF9C8B63);
        Paper.strip(canvas, x, y, w, h, part.x * 31 + part.y, 1, 0);
        int at = y + 5;
        for (FormattedCharSequence line : heading) {
            canvas.text(line, x + 6, at, Paper.INK, false);
            at += 10;
        }
        for (FormattedCharSequence line : body) {
            canvas.text(line, x + 6, at, 0xFF6B5C43, false);
            at += 10;
        }
    }

    // ---- hands --------------------------------------------------------------------------

    private List<Part> reachable() {
        return card == null ? board : card.parts;
    }

    private Part partUnderHand() {
        double x = card == null ? handX : handX - CARD_X;
        double y = card == null ? handY : handY - CARD_Y;
        for (Part part : reachable()) if (part.contains(x, y)) return part;
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() > 1 || carrying) return carrying;
        moveHand(event.x(), event.y());
        focused = null;
        held = partUnderHand();
        if (held == null) {
            boolean besideCard = handX < CARD_X || handY < CARD_Y || handX >= CARD_X + Card.WIDTH || handY >= CARD_Y + Card.HEIGHT;
            if (card != null && besideCard) closeCard();
        } else if (event.button() == 0 && held instanceof ChatJack jack && jack.line == chatLine()) {
            carrying = true;
            carried = false;
            Part.sound(SoundEvents.TRIPWIRE_CLICK_OFF, 1.4f);
        } else {
            held.use(event.button() == 0 ? 1 : -1);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        carried |= carrying;
        return carrying;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (carrying && event.button() != 0) return true;
        held = null;
        if (!carrying) return false;
        carrying = false;
        moveHand(event.x(), event.y());
        int nearest = chatLine();
        double best = 18;
        for (int i = 0; carried && i < LINES.length; i++) {
            double distance = Math.hypot(handX - jackX(i), handY - CHAT_JACK_Y);
            if (distance < best) {
                best = distance;
                nearest = i;
            }
        }
        plugChatInto(nearest);
        return true;
    }

    private static void plugChatInto(int line) {
        ModConfig.INSTANCE.chatTranslationProvider = LINES[line];
        Part.sound(SoundEvents.TRIPWIRE_CLICK_ON, 1.6f);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        // Touchpads send many small steps where a wheel sends one.
        scrolled += vertical;
        if (Math.abs(scrolled) < 1) return true;
        if (hovered instanceof Controls.Dial dial) dial.turn(scrolled > 0 ? 1 : -1);
        scrolled = 0;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            if (card != null) closeCard();
            else onClose();
        } else if (event.isPaste() && card != null) {
            card.paste();
        } else if (event.isCycleFocus()) {
            focus(event.hasShiftDown() ? -1 : 1);
        } else if (event.isDown() || event.isUp()) {
            focus(event.isDown() ? 1 : -1);
        } else if (event.isLeft() || event.isRight()) {
            if (focused instanceof Controls.Dial dial) dial.turn(event.isRight() ? 1 : -1);
            else focus(event.isRight() ? 1 : -1);
        } else if (focused != null && event.isSelection()) {
            focused.use(1);
        } else if (card == null && NPCTranslatorClient.menuKey.matches(event)) {
            onClose();
        } else {
            return false;
        }
        return true;
    }

    private void focus(int direction) {
        List<Part> parts = reachable();
        int at = parts.indexOf(focused);
        if (at < 0) at = direction > 0 ? -1 : parts.size();
        focused = parts.get(Math.floorMod(at + direction, parts.size()));
        minecraft.getNarrator().saySystemNow(Component.empty().append(focused.name()).append(". ").append(focused.note()));
    }

    // ---- cards and leaving --------------------------------------------------------------

    private void open(Card next) {
        card = next;
        cardRise = 0;
        focused = null;
        Part.sound(SoundEvents.BOOK_PAGE_TURN, 1.0f);
    }

    private void closeCard() {
        card = null;
        focused = null;
        Part.sound(SoundEvents.BOOK_PAGE_TURN, 0.8f);
    }

    public void openLineCard(TranslationProvider provider) {
        open(new Card.Line(provider, this::closeCard, url -> ConfirmLinkScreen.confirmLinkNow(this, URI.create(url))));
    }

    public void openLanguageCard() {
        open(Card.languages(this::closeCard));
    }

    @Override
    public void removed() {
        ModConfig.save();
    }

    @Override
    public void onClose() {
        Game.setScreen(parent);
    }

    // ---- fixed parts --------------------------------------------------------------------

    private final class LanguageWindow extends Part {
        LanguageWindow() {
            super(147, 14, 188, 18);
        }

        @Override
        Component name() {
            return Card.text("language");
        }

        @Override
        Component note() {
            return Controls.board("language");
        }

        @Override
        void draw(Canvas canvas, Font font, boolean held) {
            ModConfig config = ModConfig.INSTANCE;
            Component shown = config.useGameLanguage
                    ? Component.translatable("npctranslator.card.game_language", NPCTranslatorClient.target().code())
                    : Component.literal(Card.nativeName(config.targetLanguage));
            write(canvas, font, shown, 241 - Math.min(widthOf(font, shown), 168) / 2, 19, 168, Paper.INK, false);
        }

        @Override
        void use(int direction) {
            openLanguageCard();
        }
    }

    private final class NamePlate extends Part {
        private final int line;

        NamePlate(int line) {
            super(stripX(line) + 1, 40, 60, 30);
            this.line = line;
        }

        @Override
        Component name() {
            return Component.literal(LINES[line].displayName);
        }

        @Override
        Component note() {
            return Controls.board(ModConfig.INSTANCE.isReady(LINES[line]) ? "plate" : "needs_key");
        }

        @Override
        void draw(Canvas canvas, Font font, boolean held) {
            ModConfig config = ModConfig.INSTANCE;
            int lamp;
            if (!config.enabled) lamp = 3;
            else if (!config.isReady(LINES[line])) lamp = 0;
            else lamp = NPCTranslatorClient.TRANSLATOR.hasFault(LINES[line]) ? 2 : 1;
            sprite(canvas, stripX(line) + 26, 42, 80 + lamp * 11, 0, 9, 9);
            Component name = Component.literal(LINES[line].shortName);
            canvas.text(name, stripX(line) + 31 - font.width(name) / 2, 59, held ? Paper.RED_INK : Paper.INK, false);
        }

        @Override
        void use(int direction) {
            openLineCard(LINES[line]);
        }
    }

    private static final class ChatJack extends Part {
        private final int line;

        ChatJack(int line) {
            super(jackX(line) - 20, CHAT_JACK_Y - 8, 28, 17);
            this.line = line;
        }

        @Override
        Component name() {
            return Component.empty().append(Controls.board("chat")).append(": " + LINES[line].displayName);
        }

        @Override
        Component note() {
            return Component.translatable("npctranslator.board.chat_jack", LINES[line].displayName);
        }

        @Override
        void draw(Canvas canvas, Font font, boolean held) {
        }

        @Override
        void use(int direction) {
            plugChatInto(line);
        }
    }

    private static final class ItemJack extends Part {
        private final int line;

        ItemJack(int line) {
            super(jackX(line) - 20, ITEM_JACK_Y - 8, 28, 17);
            this.line = line;
        }

        @Override
        Component name() {
            return Component.empty().append(Controls.board("item")).append(": " + LINES[line].displayName);
        }

        @Override
        Component note() {
            KeyMapping key = NPCTranslatorClient.itemKeys.get(LINES[line]);
            return key.isUnbound()
                    ? Component.translatable("npctranslator.board.item_jack_unbound", LINES[line].displayName)
                    : Component.translatable("npctranslator.board.item_jack", LINES[line].displayName, keyName(key));
        }

        @Override
        void draw(Canvas canvas, Font font, boolean held) {
        }

        @Override
        void use(int direction) {
            boolean in = !ModConfig.INSTANCE.itemEnabled(LINES[line]);
            ModConfig.INSTANCE.setItemEnabled(LINES[line], in);
            sound(in ? SoundEvents.TRIPWIRE_CLICK_ON : SoundEvents.TRIPWIRE_CLICK_OFF, 1.8f);
        }
    }

    private static final class MainSwitch extends Part {
        MainSwitch() {
            super(343, 37, 46, 84);
        }

        @Override
        Component name() {
            return Controls.option("enabled");
        }

        @Override
        Component note() {
            return Controls.option("enabled.tooltip");
        }

        @Override
        void draw(Canvas canvas, Font font, boolean held) {
            sprite(canvas, 354, 48, ModConfig.INSTANCE.enabled ? 0 : 26, 40, 24, 62);
        }

        @Override
        void use(int direction) {
            ModConfig.INSTANCE.enabled = !ModConfig.INSTANCE.enabled;
            sound(SoundEvents.IRON_TRAPDOOR_CLOSE, ModConfig.INSTANCE.enabled ? 1.3f : 0.9f);
        }
    }

    /** The loose end of a cord. A hand holds it, or it travels to its socket by itself. */
    private static final class Plug {
        private final Cord cord;
        private float fromX;
        private float fromY;
        private float x;
        private float y;

        Plug(float slack) {
            cord = new Cord(slack);
        }

        void jumpTo(float fromX, float fromY, float x, float y) {
            this.fromX = fromX;
            this.fromY = fromY;
            this.x = x;
            this.y = y;
            cord.place(fromX, fromY, x, y);
        }

        void holdAt(float x, float y) {
            this.x = x;
            this.y = y;
        }

        void moveTo(float targetX, float targetY, float seconds) {
            float reach = 1 - (float) Math.exp(-14 * seconds);
            x += (targetX - x) * reach;
            y += (targetY - y) * reach;
            if (Math.hypot(targetX - x, targetY - y) < 0.4) {
                x = targetX;
                y = targetY;
            }
        }

        void draw(Canvas canvas, float seconds, int body, int light, int dark, int kind) {
            cord.move(fromX, fromY, x, y, seconds);
            if (Math.hypot(x - fromX, y - fromY) < 1) {
                Part.sprite(canvas, Math.round(x) - 3, Math.round(y) - 13, kind * 8, 16, 7, 15);
                return;
            }
            cord.draw(canvas, body, light, dark);
            Part.sprite(canvas, Math.round(x) - 4, Math.round(y) - 4, 16 + kind * 10, 16, 9, 9);
        }
    }
}
