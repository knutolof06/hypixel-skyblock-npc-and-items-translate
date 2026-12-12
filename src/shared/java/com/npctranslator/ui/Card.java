package com.npctranslator.ui;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Model;
import com.npctranslator.config.ModConfig.TranslationLanguage;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.translate.Languages;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.Translator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** A card that lies on top of the board. Its ruled lines are 14 apart; text sits on them. */
class Card {

    static final int WIDTH = 236;
    static final int HEIGHT = 160;
    private static final int FIRST_LINE = 27;
    private static final int LINE = 14;

    final Look look;
    final Component title;
    final List<Part> parts = new ArrayList<>();

    Card(Look look, Component title, Runnable close) {
        this.look = look;
        this.title = title;
        parts.add(new Stamp(WIDTH - 20, 6, 12, Component.literal("x"), close) {
            @Override
            void draw(Canvas canvas, Font font, Look look, boolean held) {
                box(canvas, font, look.heading());
            }
        });
    }

    void draw(Canvas canvas, Font font, Part held) {
        canvas.fill(3, 4, WIDTH, HEIGHT, 0x50000000);
        canvas.picture(look.card(), 0, 0, 0, 0, WIDTH, HEIGHT, 256, 256);
        Part.write(canvas, font, title, 10, 8, WIDTH - 40, look.heading(), false);
        for (Part part : parts) ((Written) part).draw(canvas, font, look, part == held);
    }

    void paste() {
    }

    /** @return the first line that is still free */
    int writeLines(Canvas canvas, Font font, Component text, int line) {
        for (FormattedCharSequence row : Part.wrap(font, text, WIDTH - 22)) canvas.text(row, 10, line(line++), look.ink(), false);
        return line;
    }

    static Component text(String key) {
        return Component.translatable("npctranslator.card." + key);
    }

    static int line(int index) {
        return FIRST_LINE + index * LINE;
    }

    // ---- an engine's card ---------------------------------------------------------------

    static final class Line extends Card {
        private static final int MODELS = 5;

        private final TranslationProvider provider;
        private Component found = Component.empty();
        private Component result = Component.empty();
        private int resultColor;
        private final int testWidth;

        Line(Look look, TranslationProvider provider, Runnable close, Consumer<String> openLink) {
            super(look, Component.literal(provider.displayName), close);
            this.provider = provider;
            Font font = Minecraft.getInstance().font;
            if (provider == TranslationProvider.OLLAMA) {
                stamps(font, new Stamp(0, 0, 0, text("ollama.again"), this::lookForModels),
                        new Stamp(0, 0, 0, text("ollama.get"), () -> openLink.accept(keyPage(provider))));
                lookForModels();
            } else if (provider != TranslationProvider.GOOGLE) {
                stamps(font, new Stamp(0, 0, 0, text("paste"), this::paste),
                        new Stamp(0, 0, 0, text("erase"), () -> setKey("")),
                        new Stamp(0, 0, 0, text("get"), () -> openLink.accept(keyPage(provider))));
                Model[] models = ModConfig.models(provider);
                for (int i = 0; i < models.length; i++) {
                    Model model = models[i];
                    boolean columns = models.length > MODELS;
                    parts.add(new Choice(i < MODELS ? 10 : 122, line(2 + i % MODELS) - 2, columns ? 106 : 216, Component.literal(model.label()),
                            () -> ModConfig.INSTANCE.model(provider) == model, () -> ModConfig.INSTANCE.setModel(model)) {
                        @Override
                        Component note() {
                            return model.paid() ? text("paid") : super.note();
                        }
                    });
                }
            }
            testWidth = Math.min(Part.widthOf(font, text("test")) + 8, 100);
            parts.add(new Stamp(10, line(7) - 2, testWidth, text("test"), this::ring) {
                /** The answer can be longer than its line on the card. */
                @Override
                Component note() {
                    return result;
                }
            });
        }

        private void stamps(Font font, Stamp... stamps) {
            int at = 10;
            for (Stamp stamp : stamps) {
                int width = Math.min(Part.widthOf(font, stamp.label) + 8, WIDTH - 10 - at);
                parts.add(new Stamp(at, line(1) - 2, width, stamp.label, stamp.action));
                at += width + 5;
            }
        }

        /** Only Ollama itself knows which models are on this computer. */
        private void lookForModels() {
            found = text("ollama.looking");
            NPCTranslatorClient.WORKERS.execute(() -> {
                try {
                    List<String> models = NPCTranslatorClient.TRANSLATOR.ollamaModels();
                    Minecraft.getInstance().execute(() -> offer(models, text(models.isEmpty() ? "ollama.none" : "ollama.choose")));
                } catch (TranslateException e) {
                    Minecraft.getInstance().execute(() -> offer(List.of(), NPCTranslatorClient.explain(e)));
                }
            });
        }

        private void offer(List<String> models, Component caption) {
            found = caption;
            ModConfig config = ModConfig.INSTANCE;
            List<String> shown = new ArrayList<>(models);
            // There is room for five, and the one in use has to be among them.
            if (shown.indexOf(config.ollamaModel) >= MODELS) Collections.swap(shown, shown.indexOf(config.ollamaModel), 0);
            parts.removeIf(Choice.class::isInstance);
            for (int i = 0; i < Math.min(MODELS, shown.size()); i++) {
                String model = shown.get(i);
                parts.add(parts.size() - 1, new Choice(10, line(2 + i) - 2, 216, Component.literal(model), () -> config.ollamaModel.equals(model), () -> {
                    config.ollamaModel = model;
                    NPCTranslatorClient.TRANSLATOR.forgetFault(provider);
                }));
            }
        }

        static String keyPage(TranslationProvider provider) {
            return switch (provider) {
                case GEMINI -> "https://aistudio.google.com/app/apikey";
                case GROQ -> "https://console.groq.com/keys";
                case MISTRAL -> "https://console.mistral.ai/api-keys/";
                case OPENROUTER -> "https://openrouter.ai/settings/keys";
                case GOOGLE -> "https://translate.google.com";
                case OLLAMA -> "https://ollama.com/download";
            };
        }

        @Override
        void draw(Canvas canvas, Font font, Part held) {
            super.draw(canvas, font, held);
            if (provider == TranslationProvider.GOOGLE) {
                writeLines(canvas, font, text("free_line"), 0);
            } else if (provider == TranslationProvider.OLLAMA) {
                Part.write(canvas, font, found, 10, line(0), WIDTH - 20, look.faded(), false);
            } else {
                canvas.text(text("key"), 10, line(0), look.faded(), false);
                int at = 10 + Part.widthOf(font, text("key")) + 8;
                String key = ModConfig.INSTANCE.apiKey(provider);
                Component shown = key.isEmpty() ? text("empty") : Component.literal(mask(key));
                Part.write(canvas, font, shown, at, line(0), WIDTH - 10 - at, key.isEmpty() ? look.faded() : look.ink(), false);
            }
            Part.write(canvas, font, result, testWidth + 16, line(7), WIDTH - testWidth - 26, resultColor, false);
        }

        /** Enough of the key to recognise it, too little to use it from a screenshot. */
        static String mask(String key) {
            return "************" + (key.length() >= 16 ? key.substring(key.length() - 4) : "");
        }

        @Override
        void paste() {
            if (provider == TranslationProvider.GOOGLE || provider == TranslationProvider.OLLAMA) return;
            String clip = Minecraft.getInstance().keyboardHandler.getClipboard().replaceAll("\\s", "");
            if (!clip.isEmpty() && clip.length() <= 300) setKey(clip);
        }

        private void setKey(String key) {
            ModConfig.INSTANCE.setApiKey(provider, key);
            ModConfig.save();
            NPCTranslatorClient.TRANSLATOR.forgetFault(provider);
            result = Component.empty();
        }

        private void ring() {
            result = text("testing");
            resultColor = look.faded();
            Translator.Target target = NPCTranslatorClient.target();
            NPCTranslatorClient.work(provider, () -> {
                try {
                    String answer = NPCTranslatorClient.TRANSLATOR.chatLine("Hello, traveler!", target, provider);
                    Minecraft.getInstance().execute(() -> {
                        result = Component.translatable("npctranslator.card.answer", answer);
                        resultColor = look.ink();
                        Part.sound(SoundEvents.COPPER_BULB_TURN_ON, 1.2f);
                    });
                } catch (TranslateException e) {
                    Minecraft.getInstance().execute(() -> {
                        result = NPCTranslatorClient.explain(e);
                        resultColor = look.accent();
                        Part.sound(SoundEvents.COPPER_BULB_TURN_OFF, 1.2f);
                    });
                }
            });
        }
    }

    // ---- the language card --------------------------------------------------------------

    static Card languages(Look look, Runnable close) {
        Card card = new Card(look, text("language"), close);
        ModConfig config = ModConfig.INSTANCE;
        String game = Languages.codeFor(Minecraft.getInstance().options.languageCode);
        card.parts.add(new Choice(10, line(0) - 2, 106, Component.translatable("npctranslator.card.game_language", game),
                () -> config.useGameLanguage, () -> config.useGameLanguage = true));
        int slot = 1;
        for (TranslationLanguage language : TranslationLanguage.values()) {
            card.parts.add(new Choice(slot < 9 ? 10 : 122, line(slot % 9) - 2, 106, Component.literal(nativeName(language)),
                    () -> !config.useGameLanguage && config.targetLanguage == language, () -> {
                config.useGameLanguage = false;
                config.targetLanguage = language;
            }));
            slot++;
        }
        return card;
    }

    /** "German (Deutsch)" is listed as "Deutsch": the reader is looking for their own word for it. */
    static String nativeName(TranslationLanguage language) {
        int open = language.englishName.indexOf('(');
        return open < 0 ? language.englishName : language.englishName.substring(open + 1, language.englishName.length() - 1);
    }

    // ---- the first card a new player sees -----------------------------------------------

    static Card tips(Look look, Runnable close) {
        return new Card(look, Component.translatable("npctranslator.welcome.title"), close) {
            @Override
            void draw(Canvas canvas, Font font, Part held) {
                super.draw(canvas, font, held);
                Component itemKey = NPCTranslatorClient.itemKeys.get(TranslationProvider.GOOGLE).getTranslatedKeyMessage();
                int line = writeLines(canvas, font, Component.translatable("npctranslator.welcome.line1"), 0);
                line = writeLines(canvas, font, Component.translatable("npctranslator.welcome.line2", Component.translatable("npctranslator.button"), itemKey), line);
                writeLines(canvas, font, Component.translatable("npctranslator.welcome.line3", NPCTranslatorClient.menuKey.getTranslatedKeyMessage()), line);
            }
        };
    }

    // ---- things written on cards --------------------------------------------------------

    abstract static class Written extends Part {
        Written(int x, int y, int width, int height) {
            super(x, y, width, height);
        }

        abstract void draw(Canvas canvas, Font font, Look look, boolean held);
    }

    static class Stamp extends Written {
        final Component label;
        final Runnable action;

        Stamp(int x, int y, int width, Component label, Runnable action) {
            super(x, y, width, 11);
            this.label = label;
            this.action = action;
        }

        @Override
        Component name() {
            return label;
        }

        @Override
        void draw(Canvas canvas, Font font, Look look, boolean held) {
            box(canvas, font, held ? look.accent() : look.ink());
        }

        void box(Canvas canvas, Font font, int ink) {
            canvas.fill(x, y, width, 1, ink);
            canvas.fill(x, y + 10, width - 1, 1, ink);
            canvas.fill(x, y + 1, 1, 9, ink);
            canvas.fill(x + width - 1, y, 1, 10, ink);
            write(canvas, font, label, x + (width - Math.min(widthOf(font, label), width - 6) + 1) / 2, y + 2, width - 6, ink, false);
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1.4f);
            action.run();
        }
    }

    /** A box to cross in pencil. */
    static class Choice extends Written {
        private final Component label;
        private final BooleanSupplier chosen;
        private final Runnable choose;

        Choice(int x, int y, int width, Component label, BooleanSupplier chosen, Runnable choose) {
            super(x, y, width, 12);
            this.label = label;
            this.chosen = chosen;
            this.choose = choose;
        }

        @Override
        Component name() {
            return label;
        }

        boolean isCutShort(Font font) {
            return widthOf(font, label) > width - 12;
        }

        @Override
        void draw(Canvas canvas, Font font, Look look, boolean held) {
            box(canvas, look, x, y, chosen.getAsBoolean());
            write(canvas, font, label, x + 12, y + 2, width - 12, chosen.getAsBoolean() ? look.ink() : look.faded(), false);
        }

        static void box(Canvas canvas, Look look, int x, int y, boolean crossed) {
            canvas.fill(x, y + 2, 7, 1, look.faded());
            canvas.fill(x, y + 8, 7, 1, look.faded());
            canvas.fill(x, y + 3, 1, 5, look.faded());
            canvas.fill(x + 6, y + 3, 1, 5, look.faded());
            if (!crossed) return;
            // Two quick strokes that overshoot the box.
            int[][] cross = {{-1, 1}, {0, 2}, {1, 3}, {2, 4}, {3, 5}, {4, 6}, {5, 7}, {6, 8}, {7, 1}, {6, 2}, {5, 3}, {4, 4}, {2, 6}, {1, 7}, {0, 8}, {8, 0}};
            for (int[] dot : cross) canvas.fill(x + dot[0], y + dot[1], 1, 1, look.accent());
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1.7f);
            choose.run();
        }
    }
}
