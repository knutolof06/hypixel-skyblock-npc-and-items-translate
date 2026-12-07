package com.npctranslator.ui;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.chat.CallLog;
import com.npctranslator.chat.Quest;
import com.npctranslator.chat.WordBook;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.item.ItemTranslator;
import com.npctranslator.platform.Outside;
import com.npctranslator.speech.Speech;
import com.npctranslator.translate.SharedLines;
import com.npctranslator.translate.Terms;
import com.npctranslator.translate.TranslateException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.ObjIntConsumer;

/**
 * The ledger beside the board: today's calls, words to learn, fixed terms, shared files and the
 * settings that found no place on the boards. Its ruled lines are 12 apart.
 */
public final class BookScreen extends Desk {

    private enum Tab { CALLS, WORDS, TERMS, SHARE, MORE }

    private static final Identifier BOARD = Identifier.fromNamespaceAndPath(NPCTranslatorClient.MOD_ID, "textures/gui/book/board.png");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final int LEFT = 24;
    private static final int RIGHT = 214;
    private static final int ROOM = 166;
    /** The last row of a page has the page number. */
    private static final int LAST = 14;

    /** The book falls open where it was closed. */
    private static Tab tab = Tab.CALLS;

    private record Print(FormattedCharSequence text, int x, int y, int color) {
    }

    private final List<Print> prints = new ArrayList<>();
    private final Random random = new Random();
    private final EditBox search = box(40, this::searchAgain);
    private final EditBox english = box(Terms.MAX_LENGTH, () -> { });
    private final EditBox own = box(Terms.MAX_LENGTH, () -> { });
    private EditBox typing;
    private int leftPage;
    private int rightPage;
    private int leftPages = 1;
    private int rightPages = 1;
    private int version = -1;
    private Component message = Component.empty();

    private CallLog.Call call;
    private CallLog.Call asking;
    private WordBook.Word word;
    private WordBook.Question question;
    private String guess;

    public BookScreen(Screen parent) {
        super(parent, Design.SWITCHBOARD);
    }

    private static EditBox box(int longest, Runnable changed) {
        EditBox box = new EditBox(Minecraft.getInstance().font, 0, 0, ROOM, 12, Component.empty());
        box.setMaxLength(longest);
        box.setResponder(text -> changed.run());
        return box;
    }

    private static Component text(String key, Object... with) {
        return Component.translatable("npctranslator.book." + key, with);
    }

    private static String code() {
        return NPCTranslatorClient.target().code();
    }

    private static int row(int index) {
        return 29 + index * 12;
    }

    // ---- writing the pages --------------------------------------------------------------

    private void rebuild() {
        int at = parts.indexOf(focused);
        version = CallLog.version() + WordBook.version();
        parts.clear();
        prints.clear();
        leftPages = 1;
        rightPages = 1;
        for (Tab each : Tab.values()) parts.add(new TabPart(each));
        switch (tab) {
            case CALLS -> calls();
            case WORDS -> words();
            case TERMS -> terms();
            case SHARE -> share();
            case MORE -> more();
        }
        pager(LEFT, leftPage, leftPages, page -> leftPage = page);
        pager(RIGHT, rightPage, rightPages, page -> rightPage = page);
        focused = at < 0 ? null : parts.get(Math.min(at, parts.size() - 1));
    }

    private void searchAgain() {
        leftPage = 0;
        rebuild();
    }

    private void turnTo(Tab next) {
        tab = next;
        leftPage = 0;
        rightPage = 0;
        message = Component.empty();
        stopTyping();
        rebuild();
    }

    private void pager(int x, int page, int pages, IntConsumer turn) {
        if (pages < 2) return;
        Component count = Component.literal(page + 1 + "/" + pages);
        prints.add(new Print(count.getVisualOrderText(), x + (ROOM - font.width(count)) / 2, row(LAST), look.faded()));
        if (page > 0) stamp(x, LAST, arrow("<", ">"), () -> turn(turn, page - 1));
        if (page < pages - 1) stamp(x + ROOM - 14, LAST, arrow(">", "<"), () -> turn(turn, page + 1));
    }

    /** Text that runs from right to left is drawn with its brackets turned around. */
    private static Component arrow(String normal, String turned) {
        return Component.literal(Language.getInstance().isDefaultRightToLeft() ? turned : normal);
    }

    private void turn(IntConsumer turn, int page) {
        turn.accept(page);
        rebuild();
    }

    /** @return the place for the next stamp beside it */
    private int stamp(int x, int row, Component label, Runnable action) {
        int end = (x < RIGHT ? LEFT : RIGHT) + ROOM;
        int width = Math.min(Math.max(14, Part.widthOf(font, label) + 8), Math.max(14, end - x));
        parts.add(new Card.Stamp(x, row(row) - 2, width, label, action));
        return x + width + 5;
    }

    /** @return the row after the text */
    private int print(Component text, int x, int row, int color) {
        for (FormattedCharSequence line : Part.wrap(font, text, ROOM)) prints.add(new Print(line, x, row(row++), color));
        return row;
    }

    /** Gives each thing a row of the left page. */
    private <T> void list(List<T> things, int first, ObjIntConsumer<T> write) {
        int room = LAST - first;
        leftPages = Math.max(1, (things.size() + room - 1) / room);
        leftPage = Math.min(leftPage, leftPages - 1);
        List<T> here = things.subList(leftPage * room, Math.min(things.size(), (leftPage + 1) * room));
        for (int i = 0; i < here.size(); i++) write.accept(here.get(i), first + i);
    }

    // ---- calls --------------------------------------------------------------------------

    private void calls() {
        parts.add(new Field(LEFT, 0, search, text("search"), () -> { }));
        List<CallLog.Call> all = CallLog.calls();
        if (all.isEmpty()) print(text("calls.empty"), LEFT, 2, look.faded());
        list(all.stream().filter(each -> each.matches(search.getValue())).toList(), 1, (each, row) -> {
            CallLog.Line first = each.lines.get(0);
            Component title = Component.literal(each.speaker + "  ")
                    .append(Component.literal(first.isIn(code()) ? first.translated : first.said).withColor(look.faded()));
            parts.add(new Entry(row, title, Component.literal(clock(each)), () -> call == each, () -> open(each)));
        });
        if (call == null) {
            print(text("calls.help"), RIGHT, 0, look.faded());
            return;
        }
        Component time = Component.literal(clock(call));
        int timeWidth = font.width(time);
        prints.add(new Print(FormattedCharSequence.composite(Part.wrap(font, Component.literal(call.speaker), ROOM - timeWidth - 6).get(0)), RIGHT, row(0), look.heading()));
        prints.add(new Print(time.getVisualOrderText(), RIGHT + ROOM - timeWidth, row(0), look.faded()));
        stamp(stamp(RIGHT, 1, text("listen"), this::listen), 1, text("task"), this::askTask);

        List<IntConsumer> rows = new ArrayList<>();
        lines(rows, message, look.accent());
        if (call.hasTask(code())) lines(rows, call.task.isEmpty() ? text("task.none") : Component.literal("> " + call.task), look.accent());
        for (CallLog.Line line : call.lines) {
            lines(rows, Component.literal(line.isIn(code()) ? line.translated : "..."), look.ink());
            original(rows, line.said);
        }
        int room = LAST - 2;
        rightPages = (rows.size() + room - 1) / room;
        rightPage = Math.min(rightPage, rightPages - 1);
        List<IntConsumer> here = rows.subList(rightPage * room, Math.min(rows.size(), (rightPage + 1) * room));
        for (int i = 0; i < here.size(); i++) here.get(i).accept(2 + i);
    }

    private void lines(List<IntConsumer> rows, Component text, int color) {
        if (text.getString().isEmpty()) return;
        for (FormattedCharSequence line : Part.wrap(font, text, ROOM)) rows.add(row -> prints.add(new Print(line, RIGHT, row(row), color)));
    }

    /** What the NPC said, word by word. */
    private void original(List<IntConsumer> rows, String said) {
        String[] words = said.split(" ");
        for (int i = 0; i < words.length; ) {
            int from = i;
            int width = 0;
            while (i < words.length && (i == from || width + font.width(words[i]) <= ROOM)) width += font.width(words[i++]) + 4;
            int to = i;
            rows.add(row -> {
                int at = RIGHT;
                for (int j = from; j < to; j++) {
                    parts.add(new Spoken(at, row, font.width(words[j]), words[j], said));
                    at += font.width(words[j]) + 4;
                }
            });
        }
    }

    private static String clock(CallLog.Call call) {
        return CLOCK.format(Instant.ofEpochMilli(call.time).atZone(ZoneId.systemDefault()));
    }

    private void open(CallLog.Call next) {
        call = next;
        rightPage = 0;
        message = Component.empty();
        CallLog.translate(next, this::complain);
        rebuild();
    }

    private void complain(TranslateException error) {
        message = NPCTranslatorClient.explain(error);
        rightPage = 0;
        rebuild();
    }

    private void listen() {
        boolean translated = call.lines.stream().allMatch(line -> line.isIn(code()));
        Speech.repeat(call.lines.stream().map(line -> translated ? line.translated : line.said).toList(), translated ? code() : "en", call.speaker);
    }

    private void askTask() {
        if (asking == call) return;
        asking = call;
        message = Component.literal("...");
        rightPage = 0;
        Quest.ask(call, error -> {
            asking = null;
            complain(error);
        }, () -> {
            asking = null;
            message = Component.empty();
            rebuild();
        });
        rebuild();
    }

    // ---- words --------------------------------------------------------------------------

    private void words() {
        List<WordBook.Word> all = WordBook.words(code());
        if (all.isEmpty()) print(text("words.empty"), LEFT, 0, look.faded());
        list(all, 0, (each, row) -> parts.add(new Entry(row, Component.literal(each.word), Component.literal(each.meaning), () -> word == each, () -> choose(word == each ? null : each))));
        if (word != null && all.contains(word)) {
            int row = print(Component.literal(word.word), RIGHT, 0, look.heading());
            row = print(Component.literal(word.meaning), RIGHT, row, look.ink());
            row = print(Component.literal(word.sentence), RIGHT, row + 1, look.faded());
            int below = Math.min(row + 1, LAST);
            stamp(stamp(RIGHT, below, text("quiz"), () -> choose(null)), below, Card.text("erase"), () -> WordBook.erase(word));
            return;
        }
        if (question == null || !all.contains(question.word())) nextQuestion();
        if (question == null) print(text("quiz.more"), RIGHT, 0, look.faded());
        else quiz();
    }

    private void choose(WordBook.Word next) {
        word = next;
        rebuild();
    }

    private void quiz() {
        print(text("quiz.ask"), RIGHT, 0, look.faded());
        prints.add(new Print(Component.literal(question.word().word).getVisualOrderText(), RIGHT, row(1), look.heading()));
        List<FormattedCharSequence> sentence = Part.wrap(font, Component.literal(question.word().sentence), ROOM);
        for (int i = 0; i < Math.min(4, sentence.size()); i++) prints.add(new Print(sentence.get(i), RIGHT, row(2 + i), look.faded()));
        for (int i = 0; i < question.meanings().size(); i++) {
            String meaning = question.meanings().get(i);
            parts.add(new Card.Choice(RIGHT, row(7 + i) - 2, ROOM, Component.literal(meaning), () -> meaning.equals(guess), () -> guess(meaning)));
        }
        if (guess == null) return;
        boolean right = guess.equals(question.word().meaning);
        int row = print(right ? text("quiz.right") : text("quiz.wrong", question.word().meaning), RIGHT, 11, right ? look.ink() : look.accent());
        stamp(RIGHT, Math.min(row, LAST), text("next"), () -> {
            nextQuestion();
            rebuild();
        });
    }

    private void nextQuestion() {
        question = WordBook.question(code(), question == null ? null : question.word(), random);
        guess = null;
    }

    private void guess(String meaning) {
        if (guess != null) return;
        guess = meaning;
        boolean right = WordBook.answer(question.word(), meaning);
        Part.sound(right ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.COPPER_BULB_TURN_OFF, 1.2f);
    }

    // ---- terms --------------------------------------------------------------------------

    private void terms() {
        List<Map.Entry<String, String>> all = List.copyOf(Terms.own(code()).entrySet());
        if (all.isEmpty()) print(text("terms.empty"), LEFT, 0, look.faded());
        list(all, 0, (each, row) -> parts.add(new Entry(row, Component.literal(each.getKey()),
                each.getValue().isEmpty() ? text("terms.stays") : Component.literal(each.getValue()),
                () -> each.getKey().equals(english.getValue().strip()), () -> {
            english.setValue(each.getKey());
            own.setValue(each.getValue());
        })));
        int row = print(text("terms.help"), RIGHT, 0, look.faded());
        parts.add(new Field(RIGHT, row + 1, english, text("terms.english"), this::saveTerm));
        parts.add(new Field(RIGHT, row + 3, own, text("terms.own"), this::saveTerm));
        stamp(stamp(RIGHT, row + 5, text("save"), this::saveTerm), row + 5, Card.text("erase"), this::eraseTerm);
        stamp(RIGHT, row + 7, text("terms.skyblock"), () -> changeTerms(() -> Terms.addSkyBlockNames(code())));
    }

    private void saveTerm() {
        String term = english.getValue().strip();
        if (term.codePoints().anyMatch(Character::isLetter)) changeTerms(() -> Terms.put(code(), term, own.getValue().strip()));
    }

    private void eraseTerm() {
        String term = english.getValue().strip();
        if (Terms.own(code()).containsKey(term)) changeTerms(() -> Terms.remove(code(), term));
    }

    private void changeTerms(Runnable change) {
        change.run();
        english.setValue("");
        own.setValue("");
        ItemTranslator.forgetAll();
        rebuild();
    }

    // ---- shared files -------------------------------------------------------------------

    private void share() {
        List<SharedLines.Entry> all = SharedLines.entries();
        if (all.isEmpty()) print(text("share.empty"), LEFT, 0, look.faded());
        list(all, 0, (each, row) -> parts.add(new Entry(row, Component.literal(each.name()),
                Component.literal(each.language() + " " + (each.lines() + each.terms())), () -> false, () -> { })));
        int row = print(text("share.help"), RIGHT, 0, look.faded());
        stamp(stamp(RIGHT, row + 1, text("share.open"), this::openFolder), row + 1, text("share.again"), () -> {
            lookAgain();
            rebuild();
        });
        row = print(text("share.help_write"), RIGHT, row + 3, look.faded());
        stamp(RIGHT, row + 1, text("share.write"), () -> {
            Path file = SharedLines.export(code());
            message = file == null ? text("share.nothing") : text("share.written", file.getFileName().toString());
            rebuild();
        });
        print(message, RIGHT, Math.min(row + 3, LAST - 1), look.accent());
    }

    private static void lookAgain() {
        SharedLines.load();
        ItemTranslator.forgetAll();
    }

    private void openFolder() {
        if (SharedLines.makeFolder()) Outside.open(SharedLines.folder());
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        long taken = files.stream().filter(SharedLines::take).count();
        lookAgain();
        turnTo(Tab.SHARE);
        message = taken == 0 ? text("share.bad") : text("share.taken", taken);
        rebuild();
    }

    private void more() {
        List<Setting> extras = Setting.extras();
        for (int i = 0; i < extras.size(); i++) parts.add(new Extra(i * 2, extras.get(i)));
    }

    // ---- drawing ------------------------------------------------------------------------

    @Override
    protected void init() {
        rebuild();
    }

    @Override
    void drawBoard(Canvas canvas, Font font, float seconds) {
        if (version != CallLog.version() + WordBook.version()) rebuild();
        canvas.picture(BOARD, 0, 0, 0, 0, WIDTH, HEIGHT, 512, 256);
        for (Print print : prints) canvas.text(print.text, print.x, print.y, print.color, false);
        for (Part part : parts) ((Card.Written) part).draw(canvas, font, look, part == held);
        if (tab == Tab.MORE) explain(canvas, font);
    }

    /** The right page explains what the hand or the keyboard points at. */
    private void explain(Canvas canvas, Font font) {
        Setting setting = hovered instanceof Extra extra ? extra.setting : focused instanceof Extra extra ? extra.setting : null;
        Component body = setting != null ? setting.note() : text("more.help", NPCTranslatorClient.bookKey.getTranslatedKeyMessage(),
                NPCTranslatorClient.readKey.getTranslatedKeyMessage(), NPCTranslatorClient.replyKey.getTranslatedKeyMessage());
        int row = 0;
        if (setting != null) {
            for (FormattedCharSequence line : Part.wrap(font, setting.name(), ROOM)) canvas.text(line, RIGHT, row(row++), look.heading(), false);
        }
        for (FormattedCharSequence line : Part.wrap(font, body, ROOM)) canvas.text(line, RIGHT, row(row++), look.ink(), false);
    }

    /** Most of what is written here needs no note beside it. */
    @Override
    boolean notesOnPaper() {
        Part part = hovered != null ? hovered : focused;
        return tab != Tab.MORE && part != null && (!part.note().getString().isEmpty() || part instanceof Entry entry && entry.isCutShort(font));
    }

    // ---- hands --------------------------------------------------------------------------

    private void type(EditBox box) {
        stopTyping();
        typing = box;
        box.setFocused(true);
    }

    private void stopTyping() {
        if (typing != null) typing.setFocused(false);
        typing = null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        stopTyping();
        return super.mouseClicked(event, doubled);
    }

    @Override
    void focus(int direction) {
        super.focus(direction);
        if (focused instanceof Field field) type(field.box);
        else stopTyping();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (typing != null && !event.isCycleFocus() && !event.isUp() && !event.isDown()) {
            if (event.isEscape()) stopTyping();
            else if (event.isConfirmation()) enter();
            else typing.keyPressed(event);
            return true;
        }
        if (NPCTranslatorClient.bookKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    private void enter() {
        parts.stream().filter(part -> part instanceof Field field && field.box == typing).findFirst().ifPresent(part -> ((Field) part).enter.run());
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return typing != null && typing.charTyped(event);
    }

    /** The wheel turns the page it is over. */
    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (hovered instanceof Extra) return super.mouseScrolled(x, y, horizontal, vertical);
        int step = vertical < 0 ? 1 : -1;
        if (handX < WIDTH / 2.0) leftPage = Math.clamp(leftPage + step, 0, leftPages - 1);
        else rightPage = Math.clamp(rightPage + step, 0, rightPages - 1);
        rebuild();
        return true;
    }

    @Override
    public void removed() {
        stopTyping();
        super.removed();
    }

    // ---- what is written on the pages ---------------------------------------------------

    private final class TabPart extends Card.Written {
        private final Tab opens;

        TabPart(Tab opens) {
            super(18 + opens.ordinal() * 74, 4, 72, 16);
            this.opens = opens;
        }

        @Override
        Component name() {
            return text("tab." + opens.name().toLowerCase(Locale.ROOT));
        }

        @Override
        void draw(Canvas canvas, Font font, Look look, boolean held) {
            boolean open = tab == opens;
            int top = open ? y : y + 2;
            int face = open ? 0xFFECE2C6 : 0xFFC9B98C;
            canvas.fill(x + 2, top, width - 4, 1, open ? 0xFFF7F0DC : 0xFFD8CAA0);
            canvas.fill(x + 1, top + 1, width - 2, 1, face);
            canvas.fill(x, top + 2, width, y + height - top - 2 + (open ? 2 : 0), face);
            center(canvas, font, name(), x + width / 2, top + 4, width - 6, open ? look.heading() : look.ink());
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1.1f);
            turnTo(opens);
        }
    }

    /** One line of the list on the left page. */
    private static final class Entry extends Card.Written {
        private final Component title;
        private final Component value;
        private final BooleanSupplier chosen;
        private final Runnable action;

        Entry(int row, Component title, Component value, BooleanSupplier chosen, Runnable action) {
            super(LEFT - 4, row(row) - 2, ROOM + 8, 12);
            this.title = title;
            this.value = value;
            this.chosen = chosen;
            this.action = action;
        }

        @Override
        Component name() {
            return Component.empty().append(title).append("  ").append(value);
        }

        boolean isCutShort(Font font) {
            // What is open can be read on the right page.
            return !chosen.getAsBoolean() && widthOf(font, title) + widthOf(font, value) + 6 > ROOM;
        }

        @Override
        void draw(Canvas canvas, Font font, Look look, boolean held) {
            if (chosen.getAsBoolean()) {
                // Marked with a pen that is running dry.
                canvas.fill(x, y + 1, width - 3, 9, 0x50E0B040);
                canvas.fill(x + 2, y + 10, width - 9, 1, 0x38E0B040);
            }
            int right = Math.min(widthOf(font, value), Math.max(ROOM / 2 - 6, ROOM - 6 - widthOf(font, title)));
            write(canvas, font, title, x + 4, y + 2, ROOM - 6 - right, held ? look.accent() : look.ink(), false);
            write(canvas, font, value, x + 4 + ROOM - right, y + 2, right, look.faded(), false);
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1.4f);
            action.run();
        }
    }

    /** A word the NPC said. A click looks it up and writes it down. */
    private final class Spoken extends Card.Written {
        private final String token;
        private final String sentence;
        /** Every new word builds the page anew. */
        private final WordBook.Word known;

        Spoken(int x, int row, int width, String token, String sentence) {
            super(x, row(row) - 1, width, 11);
            this.token = token;
            this.sentence = sentence;
            this.known = WordBook.find(WordBook.bare(token), code());
        }

        @Override
        Component name() {
            return Component.literal(WordBook.bare(token));
        }

        @Override
        Component note() {
            return known == null ? Component.translatable("npctranslator.word.hover") : Component.literal(known.meaning);
        }

        @Override
        void draw(Canvas canvas, Font font, Look look, boolean held) {
            if (known != null || hovered == this) canvas.fill(x, y + 9, width - 1, 1, known != null ? look.accent() : look.faded());
            canvas.text(Component.literal(token), x, y + 1, held ? look.accent() : look.faded(), false);
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1.7f);
            WordBook.learn(token, sentence, learned -> { }, BookScreen.this::complain);
        }
    }

    /** A line to write on. */
    private final class Field extends Card.Written {
        private final EditBox box;
        private final Component hint;
        private final Runnable enter;

        Field(int x, int row, EditBox box, Component hint, Runnable enter) {
            super(x, row(row) - 2, ROOM, 12);
            this.box = box;
            this.hint = hint;
            this.enter = enter;
        }

        @Override
        Component name() {
            return hint;
        }

        @Override
        void draw(Canvas canvas, Font font, Look look, boolean held) {
            boolean writing = typing == box;
            canvas.fill(x, y + 11, width, 1, writing ? look.accent() : look.ink());
            String value = box.getValue();
            if (value.isEmpty() && !writing) {
                write(canvas, font, hint, x + 2, y + 2, width - 4, look.faded(), false);
                return;
            }
            int cursor = box.getCursorPosition();
            int from = 0;
            while (font.width(value.substring(from, cursor)) > width - 6) from++;
            canvas.text(Component.literal(font.plainSubstrByWidth(value.substring(from), width - 4)), x + 2, y + 2, look.ink(), false);
            boolean blink = System.currentTimeMillis() / 400 % 2 == 0;
            if (writing && blink) canvas.fill(x + 2 + font.width(value.substring(from, cursor)), y + 1, 1, 9, look.accent());
        }

        @Override
        void use(int direction) {
            type(box);
        }
    }

    private static final class Extra extends Card.Written {
        private final Setting setting;

        Extra(int row, Setting setting) {
            // A dial has its value in the row below.
            super(LEFT - 4, row(row) - 2, ROOM + 8, setting instanceof Setting.Dial ? 24 : 12);
            this.setting = setting;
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
        void draw(Canvas canvas, Font font, Look look, boolean held) {
            write(canvas, font, setting.title(), x + 16, y + 2, ROOM - 12, look.ink(), false);
            if (setting instanceof Setting.Toggle toggle) {
                Card.Choice.box(canvas, look, x + 4, y, toggle.on());
                return;
            }
            canvas.text(EasyDesk.RIGHT, x + 5, y + 2, look.faded(), false);
            write(canvas, font, setting.value(), x + 16, y + 14, ROOM - 12, look.accent(), false);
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
}
