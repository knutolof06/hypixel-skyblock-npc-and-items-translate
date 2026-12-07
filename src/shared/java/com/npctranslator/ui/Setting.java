package com.npctranslator.ui;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.item.ItemTranslator;
import com.npctranslator.platform.Game;
import com.npctranslator.speech.Speech;
import com.npctranslator.translate.TranslationDictionary;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/** One setting: what it is called, what it says now and how it changes. How it looks is up to the board. */
abstract class Setting {

    /** Also the translation keys of the group names. */
    static final String[] GROUPS = {"chat", "item", "voice", "bubble"};

    private final Component label;

    Setting(Component label) {
        this.label = label;
    }

    /** The short word on the board. */
    Component label() {
        return label;
    }

    /** What stands after the label on boards where a switch shows its own position. */
    Component reading() {
        return value();
    }

    abstract Component value();

    /** Full name, for the note and the narrator. */
    abstract Component name();

    /** Full name without the value. */
    Component title() {
        return name();
    }

    abstract Component note();

    /** @param direction 1 forward, -1 back */
    abstract void use(int direction);

    static Component board(String key) {
        return Component.translatable("npctranslator.board." + key);
    }

    static Component option(String key) {
        return Component.translatable("text.autoconfig.npc_translator.option." + key);
    }

    private static Component times(double value) {
        return Component.literal(String.format(Locale.ROOT, "%.2f", value));
    }

    /** Four groups of four, in the order of {@link #GROUPS}. */
    static Setting[][] table(Screen screen) {
        ModConfig config = ModConfig.INSTANCE;
        return new Setting[][]{{
                new Toggle("autoTranslateChat", board("auto"), () -> config.autoTranslateChat, on -> config.autoTranslateChat = on),
                new Toggle("onlyTranslateNpcChat", board("npc_only"), () -> config.onlyTranslateNpcChat, on -> config.onlyTranslateNpcChat = on),
                new Toggle("showTranslateButton", board("button"), () -> config.showTranslateButton, on -> config.showTranslateButton = on),
                new Push(board("book"), board("book.name"), () -> Component.translatable("npctranslator.board.book.note", NPCTranslatorClient.bookKey.getTranslatedKeyMessage()),
                        () -> "", () -> Game.setScreen(new BookScreen(screen)))
        }, {
                new Toggle("autoTranslateItems", board("auto"), () -> config.autoTranslateItems, on -> config.autoTranslateItems = on),
                new Toggle("autoFallbackOnLimit", board("spare"), () -> config.autoFallbackOnLimit, on -> config.autoFallbackOnLimit = on),
                new Push(board("keys"), Component.translatable("npctranslator.config.keybinds.name"),
                        () -> Component.translatable("npctranslator.config.keybinds.desc"), () -> "",
                        () -> Game.setScreen(new KeyBindsScreen(screen, Minecraft.getInstance().options))),
                new Push(board("forget"), Component.translatable("npctranslator.option.clearDict"),
                        () -> Component.translatable("npctranslator.board.forget.note", TranslationDictionary.size()),
                        () -> String.valueOf(TranslationDictionary.size()), NPCTranslatorClient::forgetTranslations)
        }, {
                new Toggle("enableTts", board("on"), () -> config.enableTts, on -> {
                    config.enableTts = on;
                    if (!on) Speech.stop();
                }),
                new Dial("ttsMode", null, 0, 2, 1,
                        () -> config.ttsMode.ordinal(), v -> config.ttsMode = ModConfig.TtsMode.values()[(int) Math.round(v)],
                        v -> board(List.of("npc_only", "voice_all", "voice_translated").get((int) Math.round(v)))),
                new Dial("ttsSpeed", board("speed"), 0.25, 2, 0.25, () -> config.ttsSpeed, v -> config.ttsSpeed = (float) v, Setting::times),
                new Dial("ttsPitch", board("pitch"), 0.6, 1.4, 0.05, () -> config.ttsPitch, v -> config.ttsPitch = (float) v, Setting::times)
        }, {
                new Toggle("enableChatBubbles", board("on"), () -> config.enableChatBubbles, on -> config.enableChatBubbles = on),
                new Toggle("chatBubbleNpcOnly", board("npc_only"), () -> config.chatBubbleNpcOnly, on -> config.chatBubbleNpcOnly = on),
                new Dial("chatBubbleDuration", board("time"), 3, 15, 1,
                        () -> config.chatBubbleDuration, v -> config.chatBubbleDuration = (int) Math.round(v), v -> Component.literal(Math.round(v) + "s")),
                new Dial("chatBubbleMaxDistance", board("range"), 6, 32, 2,
                        () -> config.chatBubbleMaxDistance, v -> config.chatBubbleMaxDistance = (int) Math.round(v), v -> Component.literal(Math.round(v) + "m"))
        }};
    }

    /** What the last page of the book holds. */
    static List<Setting> extras() {
        ModConfig config = ModConfig.INSTANCE;
        return List.of(
                new Toggle("showOriginal", null, () -> config.showOriginal, on -> config.showOriginal = on),
                new Toggle("joinSentences", null, () -> config.joinSentences, on -> {
                    config.joinSentences = on;
                    ItemTranslator.forgetAll();
                }),
                new Toggle("npcVoices", null, () -> config.npcVoices, on -> config.npcVoices = on),
                new Toggle("questNotes", null, () -> config.questNotes, on -> config.questNotes = on),
                new Toggle("replyButton", null, () -> config.replyButton, on -> config.replyButton = on),
                new Dial("dialect", null, 0, 3, 1,
                        () -> config.dialect.ordinal(), v -> config.dialect = ModConfig.Dialect.values()[(int) Math.round(v)],
                        v -> board("dialect." + ModConfig.Dialect.values()[(int) Math.round(v)].name().toLowerCase(Locale.ROOT))),
                new Dial("buttonPosition", null, 0, 1, 1,
                        () -> config.buttonPosition.ordinal(), v -> config.buttonPosition = ModConfig.ButtonPosition.values()[(int) Math.round(v)],
                        v -> board(Math.round(v) == 0 ? "button_start" : "button_end")));
    }

    static final class Toggle extends Setting {
        private final String option;
        private final BooleanSupplier value;
        private final Consumer<Boolean> change;

        Toggle(String option, Component label, BooleanSupplier value, Consumer<Boolean> change) {
            super(label);
            this.option = option;
            this.value = value;
            this.change = change;
        }

        boolean on() {
            return value.getAsBoolean();
        }

        @Override
        Component value() {
            return on() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        }

        @Override
        Component reading() {
            return Component.empty();
        }

        @Override
        Component name() {
            return option(option);
        }

        @Override
        Component note() {
            return option(option + ".tooltip");
        }

        @Override
        void use(int direction) {
            boolean next = !on();
            change.accept(next);
            Part.sound(SoundEvents.LEVER_CLICK, next ? 1.5f : 1.2f);
        }
    }

    /** A dial without a label of its own is named by its position: "At start", "All chat". */
    static final class Dial extends Setting {
        private final String option;
        private final boolean named;
        private final double min;
        private final double max;
        private final double step;
        private final DoubleSupplier value;
        private final DoubleConsumer change;
        private final DoubleFunction<Component> format;

        Dial(String option, Component label, double min, double max, double step,
             DoubleSupplier value, DoubleConsumer change, DoubleFunction<Component> format) {
            super(label);
            this.option = option;
            this.named = label != null;
            this.min = min;
            this.max = max;
            this.step = step;
            this.value = value;
            this.change = change;
            this.format = format;
        }

        /** Between 0 and 1. */
        double turned() {
            return (value.getAsDouble() - min) / (max - min);
        }

        boolean named() {
            return named;
        }

        int stops() {
            return (int) Math.round((max - min) / step) + 1;
        }

        @Override
        Component label() {
            return named ? super.label() : value();
        }

        @Override
        Component value() {
            return format.apply(value.getAsDouble());
        }

        @Override
        Component reading() {
            return named ? value() : Component.empty();
        }

        @Override
        Component name() {
            return Component.empty().append(title()).append(": ").append(value());
        }

        @Override
        Component title() {
            return option(option);
        }

        @Override
        Component note() {
            return option(option + ".tooltip");
        }

        /** Dials stop at their ends when turned, but a click on the last position starts over. */
        @Override
        void use(int direction) {
            double next = value.getAsDouble() + step * direction;
            if (next > max + step / 2) next = min;
            if (next < min - step / 2) next = max;
            set(next);
        }

        void turn(int direction) {
            set(value.getAsDouble() + step * direction);
        }

        private void set(double wanted) {
            double next = min + Math.round((Math.clamp(wanted, min, max) - min) / step) * step;
            if (Math.abs(next - value.getAsDouble()) < step / 10) return;
            change.accept(next);
            Part.sound(SoundEvents.COMPARATOR_CLICK, 1.6f + (float) ((next - min) / (max - min)) * 0.3f);
        }
    }

    static final class Push extends Setting {
        private final Component name;
        private final Supplier<Component> note;
        private final Supplier<String> value;
        private final Runnable action;

        Push(Component label, Component name, Supplier<Component> note, Supplier<String> value, Runnable action) {
            super(label);
            this.name = name;
            this.note = note;
            this.value = value;
            this.action = action;
        }

        @Override
        Component value() {
            return Component.literal(value.get());
        }

        @Override
        Component name() {
            return name;
        }

        @Override
        Component note() {
            return note.get();
        }

        @Override
        void use(int direction) {
            Part.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.3f);
            action.run();
        }
    }
}
