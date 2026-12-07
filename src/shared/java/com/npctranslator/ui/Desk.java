package com.npctranslator.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.platform.Game;
import com.npctranslator.platform.PaintedScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The settings screen. Everything a hand can do is here; each design says where its parts are and
 * draws them in {@link #drawBoard}.
 */
public abstract class Desk extends PaintedScreen {

    static final int WIDTH = 404;
    static final int HEIGHT = 230;
    static final TranslationProvider[] LINES = TranslationProvider.values();

    private static final int CARD_X = (WIDTH - Card.WIDTH) / 2;
    private static final int CARD_Y = 32;
    private static final int REACH = 30;
    private static final long NOTE_DELAY_MS = 350;

    final Look look;
    final Setting[][] settings = Setting.table(this);
    final List<Part> parts = new ArrayList<>();
    final List<Row> rows = new ArrayList<>();
    double handX = -1000;
    double handY = -1000;
    boolean carrying;
    Part held;
    Part hovered;
    Part focused;

    private final Screen parent;
    private Card card;
    private float cardRise;
    private long hoveredSince;
    private boolean carried;
    private double scrolled;
    private long lastFrame;

    Desk(Screen parent, Design design) {
        super(Component.literal("NPC Translator"));
        this.parent = parent;
        this.look = Look.of(design);
    }

    /** The player's board, or the gallery if they have not made it yet. */
    public static Screen open(Screen parent) {
        Design design = ModConfig.INSTANCE.design;
        return design == null ? new GalleryScreen(parent) : create(design, parent);
    }

    static Desk create(Design design, Screen parent) {
        return switch (design) {
            case PLAIN -> new PlainScreen(parent);
            case LIST -> new ListScreen(parent);
            case TILES -> new TilesScreen(parent);
            case NOTEPAD -> new NotepadScreen(parent);
            case SWITCHBOARD -> new SwitchboardScreen(parent);
            case RADIO -> new RadioScreen(parent);
            case LOOM -> new LoomScreen(parent);
            case STATION -> new StationScreen(parent);
            case CHART -> new ChartScreen(parent);
            case HANDHELD -> new HandheldScreen(parent);
        };
    }

    // ---- what a design provides ---------------------------------------------------------

    /** Draws the whole board in its own pixels, 404 by 230. */
    abstract void drawBoard(Canvas canvas, Font font, float seconds);

    /** Where the marker of the chat engine rests on this line, or null if this board has nothing to carry. */
    int[] chatSpot(int line) {
        return null;
    }

    void drawFocus(Canvas canvas, Part part) {
        outline(canvas, part, look.focus());
    }

    /** Boards that print the note themselves return false. */
    boolean notesOnPaper() {
        return true;
    }

    /** A press on something that is no setting, such as the buttons of the handheld. True if there was one. */
    boolean pressCasing() {
        return false;
    }

    // ---- what the boards ask ------------------------------------------------------------

    static int chatLine() {
        return ModConfig.INSTANCE.chatTranslationProvider.ordinal();
    }

    static boolean itemOn(int line) {
        return ModConfig.INSTANCE.itemEnabled(LINES[line]);
    }

    enum State { NO_KEY, READY, FAULT }

    static State state(int line) {
        if (!ModConfig.INSTANCE.isReady(LINES[line])) return State.NO_KEY;
        return NPCTranslatorClient.TRANSLATOR.hasFault(LINES[line]) ? State.FAULT : State.READY;
    }

    static Component status(int line) {
        return Setting.board(switch (state(line)) {
            case NO_KEY -> LINES[line] == TranslationProvider.OLLAMA ? "no_model" : "no_key";
            case READY -> "ready";
            case FAULT -> "fault";
        });
    }

    /** What an engine's card is for, where that stands on a button. */
    static Component cardLabel(int line) {
        return Card.text(switch (LINES[line]) {
            case GOOGLE -> "test";
            case OLLAMA -> "model";
            default -> "key";
        });
    }

    static Component shortName(int line) {
        return Component.literal(LINES[line].shortName);
    }

    /** The key that translates an item with this engine; empty if there is none. */
    static Component itemKey(int line) {
        KeyMapping key = NPCTranslatorClient.itemKeys.get(LINES[line]);
        return Component.literal(key.isUnbound() ? "" : key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT));
    }

    static Component language() {
        ModConfig config = ModConfig.INSTANCE;
        return config.useGameLanguage
                ? Component.translatable("npctranslator.card.game_language", NPCTranslatorClient.target().code())
                : Component.literal(Card.nativeName(config.targetLanguage));
    }

    static Component power() {
        return ModConfig.INSTANCE.enabled ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
    }

    static Component lookLabel() {
        return Component.translatable("npctranslator.design.change");
    }

    void sprite(Canvas canvas, int x, int y, int u, int v, int width, int height) {
        canvas.picture(look.parts(), x, y, u, v, width, height, 128, 128);
    }

    /** The label of a row and, flush right, what it says now. */
    static void writeRow(Canvas canvas, Font font, Setting setting, int x, int y, int room, int label, int value, boolean shadow) {
        Component reading = setting.reading();
        int width = Part.widthOf(font, reading);
        Part.write(canvas, font, setting.label(), x, y, width == 0 ? room : room - width - 3, label, shadow);
        canvas.text(reading, x + room - width, y, value, shadow);
    }

    /** The mark on a round knob, from bottom left over the top to bottom right. */
    static void pointer(Canvas canvas, int middleX, int middleY, Setting.Dial dial, int color) {
        double turn = Math.toRadians(-220 + 260 * dial.turned());
        for (int i = 2; i <= 4; i++) {
            canvas.fill(middleX + (int) Math.round(Math.cos(turn) * i), middleY + (int) Math.round(Math.sin(turn) * i), 1, 1, color);
        }
    }

    /** Moves a value towards its goal, fast at first. */
    static float glide(float from, float to, float speed, float seconds) {
        float next = from + (to - from) * (1 - (float) Math.exp(-speed * seconds));
        return Math.abs(to - next) < 0.4f ? to : next;
    }

    // ---- drawing ------------------------------------------------------------------------

    @Override
    protected void init() {
        if (ModConfig.INSTANCE.hasSeenWelcomeScreen) return;
        ModConfig.INSTANCE.hasSeenWelcomeScreen = true;
        card = Card.tips(look, this::closeCard);
    }

    /**
     * How large a pixel of the board is in the game's own units. The board fills most of the window
     * whatever the GUI scale, and its pixels stay whole where the window allows it.
     */
    static float scale(Window window) {
        float fit = Math.min(window.getWidth() / (float) WIDTH, window.getHeight() / (float) HEIGHT);
        float size = (float) Math.floor(fit * 0.92f);
        if (size < fit * 0.75f) size = (float) Math.floor(fit);
        if (size < fit * 0.75f) size = fit;
        return size / Math.max(1, window.getGuiScale());
    }

    private float scale() {
        return scale(minecraft.getWindow());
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
        drawBoard(canvas, font, seconds);
        if (focused != null && card == null) drawFocus(canvas, focused);
        if (card != null) {
            cardRise = Math.min(1, cardRise + seconds * 6);
            float left = 1 - cardRise;
            canvas.layer();
            // The whole window, or the corners of a rounded board would show.
            canvas.fill(-2000, -2000, 5000, 5000, (int) (cardRise * 0x58) << 24);
            canvas.pose().pushMatrix();
            canvas.pose().translate(CARD_X, CARD_Y + Math.round(left * left * 150));
            card.draw(canvas, font, held);
            if (focused != null) outline(canvas, focused, look.ink());
            canvas.pose().popMatrix();
        }
        canvas.pose().popMatrix();
        drawNote(canvas, mouseX, mouseY);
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
        if (part == null || carrying || card == null && !notesOnPaper()) return;
        Component note = part.note();
        boolean cutShort = part instanceof Card.Choice choice && choice.isCutShort(font);
        if (note.getString().isEmpty() && card != null && !cutShort) return;

        List<FormattedCharSequence> heading = Part.wrap(font, part.name(), 150);
        List<FormattedCharSequence> body = note.getString().isEmpty() ? List.of() : Part.wrap(font, note, 150);
        int widest = 0;
        for (FormattedCharSequence line : heading) widest = Math.max(widest, font.width(line));
        for (FormattedCharSequence line : body) widest = Math.max(widest, font.width(line));
        int w = widest + 12;
        int h = (heading.size() + body.size()) * 10 + 8;

        // As large as the print on the board, but never smaller than the game's own.
        float size = Math.max(1, scale());
        float ratio = scale() / size;
        int right = (int) (width / size);
        int bottom = (int) (height / size);
        int partX = Math.round(left() / size + (part.x + (card == null ? 0 : CARD_X)) * ratio);
        int partY = Math.round(top() / size + (part.y + (card == null ? 0 : CARD_Y)) * ratio);
        int wantedX = byHand ? (int) (mouseX / size) + 10 : partX;
        int below = byHand ? (int) (mouseY / size) + 12 : partY + Math.round((part.height + 4) * ratio);
        int above = (byHand ? (int) (mouseY / size) - 6 : partY - 4) - h;
        int x = Math.clamp(wantedX, 2, Math.max(2, right - w - 2));
        int y = below + h + 2 > bottom ? Math.max(2, above) : below;

        canvas.layer();
        canvas.pose().pushMatrix();
        canvas.pose().scale(size);
        canvas.fill(x + 2, y + 3, w, h, 0x60000000);
        canvas.fill(x - 1, y - 1, w + 2, h + 2, look.noteEdge());
        if (look.torn()) Paper.strip(canvas, x, y, w, h, part.x * 31 + part.y, 1, 0);
        else canvas.fill(x, y, w, h, look.noteFace());
        int at = y + 5;
        for (FormattedCharSequence line : heading) {
            canvas.text(line, x + 6, at, look.noteInk(), false);
            at += 10;
        }
        for (FormattedCharSequence line : body) {
            canvas.text(line, x + 6, at, look.noteBody(), false);
            at += 10;
        }
        canvas.pose().popMatrix();
    }

    // ---- hands --------------------------------------------------------------------------

    private List<Part> reachable() {
        return card == null ? parts : card.parts;
    }

    private Part partUnderHand() {
        double x = card == null ? handX : handX - CARD_X;
        double y = card == null ? handY : handY - CARD_Y;
        for (Part part : reachable()) if (part.contains(x, y)) return part;
        return null;
    }

    private boolean grabsMarker() {
        if (card != null || chatSpot(chatLine()) == null) return false;
        if (held instanceof ChatPick pick && pick.line == chatLine()) return true;
        int[] spot = chatSpot(chatLine());
        return (held == null || held instanceof ChatPick) && Math.hypot(handX - spot[0], handY - spot[1]) < 12;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        // The numbers behind these names changed in Minecraft 26.3.
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        if (carrying || !left && event.button() != InputConstants.MOUSE_BUTTON_RIGHT) return carrying;
        moveHand(event.x(), event.y());
        if (pressCasing()) return true;
        focused = null;
        held = partUnderHand();
        if (left && grabsMarker()) {
            carrying = true;
            carried = false;
            Part.sound(SoundEvents.TRIPWIRE_CLICK_OFF, 1.4f);
        } else if (held != null) {
            held.use(left ? 1 : -1);
        } else if (card != null) {
            boolean besideCard = handX < CARD_X || handY < CARD_Y || handX >= CARD_X + Card.WIDTH || handY >= CARD_Y + Card.HEIGHT;
            if (besideCard) closeCard();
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
        if (carrying && event.button() != InputConstants.MOUSE_BUTTON_LEFT) return true;
        held = null;
        if (!carrying) return false;
        carrying = false;
        moveHand(event.x(), event.y());
        int nearest = chatLine();
        double best = REACH;
        for (int i = 0; carried && i < LINES.length; i++) {
            double distance = Math.hypot(handX - chatSpot(i)[0], handY - chatSpot(i)[1]);
            if (distance < best) {
                best = distance;
                nearest = i;
            }
        }
        chooseChat(nearest);
        return true;
    }

    private static void chooseChat(int line) {
        ModConfig.INSTANCE.chatTranslationProvider = LINES[line];
        Part.sound(SoundEvents.TRIPWIRE_CLICK_ON, 1.6f);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        // Touchpads send many small steps where a wheel sends one.
        scrolled += vertical;
        if (Math.abs(scrolled) < 1) return true;
        if (hovered != null) hovered.turn(scrolled > 0 ? 1 : -1);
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
            sideways(event.isRight() ? 1 : -1);
        } else if (focused != null && event.isSelection()) {
            focused.use(1);
        } else if (card == null && NPCTranslatorClient.menuKey.matches(event)) {
            onClose();
        } else {
            return false;
        }
        return true;
    }

    /** Turns the focused part if it turns, and otherwise moves on to the next one. */
    void sideways(int direction) {
        if (focused == null || !focused.turn(direction)) focus(direction);
    }

    void focus(int direction) {
        List<Part> reachable = reachable();
        int at = reachable.indexOf(focused);
        if (at < 0) at = direction > 0 ? -1 : reachable.size();
        focused = reachable.get(Math.floorMod(at + direction, reachable.size()));
        minecraft.getNarrator().saySystemNow(Component.empty().append(focused.name()).append(". ").append(focused.note()));
    }

    // ---- cards and leaving --------------------------------------------------------------

    private void open(Card next) {
        card = next;
        cardRise = 0;
        focused = null;
        Part.sound(SoundEvents.BOOK_PAGE_TURN, 1.0f);
    }

    void closeCard() {
        card = null;
        focused = null;
        Part.sound(SoundEvents.BOOK_PAGE_TURN, 0.8f);
    }

    boolean cardOpen() {
        return card != null;
    }

    @Override
    public void removed() {
        // The screen that comes now gets the mouse button's release.
        held = null;
        carrying = false;
        ModConfig.save();
    }

    @Override
    public void onClose() {
        Game.setScreen(parent);
    }

    // ---- parts every board has ----------------------------------------------------------

    /** One setting. The board decides where it goes and what it looks like. */
    static final class Row extends Part {
        final Setting setting;
        final int group;
        final int index;

        Row(int x, int y, int width, int height, Setting[][] settings, int group, int index) {
            super(x, y, width, height);
            this.setting = settings[group][index];
            this.group = group;
            this.index = index;
        }

        @Override
        Component name() {
            return setting.name();
        }

        @Override
        Component note() {
            return setting.note();
        }

        @Override
        void use(int direction) {
            setting.use(direction);
        }

        @Override
        boolean turn(int direction) {
            if (!(setting instanceof Setting.Dial dial)) return false;
            dial.turn(direction);
            return true;
        }
    }

    Row addRow(int x, int y, int width, int height, int group, int index) {
        Row row = new Row(x, y, width, height, settings, group, index);
        rows.add(row);
        parts.add(row);
        return row;
    }

    /** Chooses the engine that translates chat. */
    static final class ChatPick extends Part {
        final int line;

        ChatPick(int line, int x, int y, int width, int height) {
            super(x, y, width, height);
            this.line = line;
        }

        @Override
        Component name() {
            return Component.empty().append(Setting.board("chat")).append(": " + LINES[line].displayName);
        }

        @Override
        Component note() {
            return Component.translatable("npctranslator.board.chat_jack", LINES[line].displayName);
        }

        @Override
        void use(int direction) {
            chooseChat(line);
        }
    }

    /** Allows or forbids an engine to translate items. */
    static final class ItemPick extends Part {
        final int line;

        ItemPick(int line, int x, int y, int width, int height) {
            super(x, y, width, height);
            this.line = line;
        }

        @Override
        Component name() {
            return Component.empty().append(Setting.board("item")).append(": " + LINES[line].displayName);
        }

        @Override
        Component note() {
            Component key = itemKey(line);
            return key.getString().isEmpty()
                    ? Component.translatable("npctranslator.board.item_jack_unbound", LINES[line].displayName)
                    : Component.translatable("npctranslator.board.item_jack", LINES[line].displayName, key);
        }

        @Override
        void use(int direction) {
            boolean on = !itemOn(line);
            ModConfig.INSTANCE.setItemEnabled(LINES[line], on);
            sound(on ? SoundEvents.TRIPWIRE_CLICK_ON : SoundEvents.TRIPWIRE_CLICK_OFF, 1.8f);
        }
    }

    /** The name of an engine: opens its card. */
    class EngineName extends Part {
        final int line;

        EngineName(int line, int x, int y, int width, int height) {
            super(x, y, width, height);
            this.line = line;
        }

        @Override
        Component name() {
            return Component.literal(LINES[line].displayName);
        }

        @Override
        Component note() {
            if (state(line) != State.NO_KEY) return Setting.board("plate");
            return Setting.board(LINES[line] == TranslationProvider.OLLAMA ? "needs_model" : "needs_key");
        }

        @Override
        void use(int direction) {
            open(new Card.Line(look, LINES[line], Desk.this::closeCard, url -> ConfirmLinkScreen.confirmLinkNow(Desk.this, URI.create(url))));
        }
    }

    final class LanguagePart extends Part {
        LanguagePart(int x, int y, int width, int height) {
            super(x, y, width, height);
        }

        @Override
        Component name() {
            return Card.text("language");
        }

        @Override
        Component note() {
            return Setting.board("language");
        }

        @Override
        void use(int direction) {
            open(Card.languages(look, Desk.this::closeCard));
        }
    }

    static final class PowerPart extends Part {
        PowerPart(int x, int y, int width, int height) {
            super(x, y, width, height);
        }

        @Override
        Component name() {
            return Setting.option("enabled");
        }

        @Override
        Component note() {
            return Setting.option("enabled.tooltip");
        }

        @Override
        void use(int direction) {
            ModConfig.INSTANCE.enabled = !ModConfig.INSTANCE.enabled;
            sound(SoundEvents.IRON_TRAPDOOR_CLOSE, ModConfig.INSTANCE.enabled ? 1.3f : 0.9f);
        }
    }

    final class LookPart extends Part {
        LookPart(int x, int y, int width, int height) {
            super(x, y, width, height);
        }

        @Override
        Component name() {
            return lookLabel();
        }

        @Override
        Component note() {
            return Component.translatable("npctranslator.design.change.note");
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1.0f);
            Game.setScreen(new GalleryScreen(parent));
        }
    }
}
