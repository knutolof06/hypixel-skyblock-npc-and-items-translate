package com.npctranslator.chat;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.chatbubble.ChatBubbleManager;
import com.npctranslator.config.ModConfig;
import com.npctranslator.platform.Basics;
import com.npctranslator.platform.Game;
import com.npctranslator.speech.Speech;
import com.npctranslator.text.ColorCodes;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.TranslationDictionary;
import com.npctranslator.translate.Translator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Adds the translate button to incoming chat and swaps lines for their translation and back. */
public final class ChatTranslator {

    public static final String TRANSLATE = "translate_npc ";
    public static final String REVERT = "revert_npc ";
    /** Followed by the number of the line and the place of the word in it. */
    public static final String WORD = "word_npc ";

    /** Chat keeps 100 lines; anything older cannot be clicked any more. */
    private static final int REMEMBERED = 400;
    private static final long QUIET_AFTER_ERROR_MS = 30_000;
    /** When chat runs faster than the engine, the rest gets a button instead of eating the player's quota. */
    private static final int AUTO_QUEUE = 12;

    /** @param entry where the call log has it; null for players */
    private record Heard(Component text, CallLog.Line entry) {
        /** What was said, without who said it. */
        String words() {
            return entry != null ? entry.said : text.getString().replaceAll("§.", "").strip();
        }
    }

    private static final Map<String, Heard> HEARD = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Heard> eldest) {
            return size() > REMEMBERED;
        }
    });
    private static final Set<String> IN_FLIGHT = new HashSet<>();
    private static int lastId;
    private static long lastAutoError;

    private ChatTranslator() {
    }

    public static boolean isNpc(String text) {
        return npcTag(text) >= 0;
    }

    /** Where an NPC's tag is, or -1. Behind "Steve: " or "<Steve>" it is only something a player typed. */
    private static int npcTag(String line) {
        int tag = line.indexOf("[NPC]");
        String before = line.substring(0, Math.max(0, tag));
        return before.contains(": ") || before.contains("<") ? -1 : tag;
    }

    public static Component onMessage(Component text, boolean overlay) {
        ModConfig config = ModConfig.INSTANCE;
        if (!config.enabled || overlay || isOurs(text)) return text;
        String plain = text.getString();
        if (plain.trim().length() < 2) return text;

        String id = String.valueOf(++lastId);
        boolean npc = isNpc(plain);
        String speaker = speaker(plain);
        String said = npc ? plain.substring(speechStart(plain)).replaceAll("§.", "").strip() : "";
        HEARD.put(id, new Heard(text.copy(), speaker == null ? null : CallLog.hear(speaker, said)));
        ChatBubbleManager.onChatMessage(id, plain);

        if (config.autoTranslateChat && (npc || !config.onlyTranslateNpcChat) && IN_FLIGHT.size() < AUTO_QUEUE
                && (!config.isPaid(config.chatTranslationProvider) || Allowance.AUTOMATIC.take(plain.length(), System.currentTimeMillis()))) {
            translate(id, true);
            // An invisible mark, so the finished translation finds this line again.
            return Component.empty().append(text.copy()).append(Component.literal("​").withStyle(clickable(TRANSLATE + id)));
        }
        if (config.ttsMode == ModConfig.TtsMode.ALL_CHAT || (config.ttsMode == ModConfig.TtsMode.NPC_ONLY && npc)) {
            Speech.say(plain, plain.substring(speechStart(plain)), "en", speaker);
        }
        return config.showTranslateButton ? withButton(text, id) : text;
    }

    private static boolean isOurs(Component text) {
        return text.getContents() instanceof TranslatableContents contents && contents.getKey().startsWith("npctranslator.");
    }

    private static Style clickable(String command) {
        return Style.EMPTY.withClickEvent(new ClickEvent.RunCommand("/" + command));
    }

    private static Component withButton(Component original, String id) {
        MutableComponent button = Component.translatable("npctranslator.button").withStyle(clickable(TRANSLATE + id)
                .withColor(ChatFormatting.AQUA)
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("npctranslator.hover"))));
        return ModConfig.INSTANCE.buttonPosition == ModConfig.ButtonPosition.END
                ? Component.empty().append(original.copy()).append(" ").append(button)
                : Component.empty().append(button).append(" ").append(original.copy());
    }

    /** Handles the hidden commands behind the chat buttons. Returns true if the command was ours. */
    public static boolean onCommand(String command) {
        String bare = command.startsWith("/") ? command.substring(1) : command;
        if (bare.startsWith(TRANSLATE)) {
            translate(bare.substring(TRANSLATE.length()).trim(), false);
        } else if (bare.startsWith(REVERT)) {
            revert(bare.substring(REVERT.length()).trim());
        } else if (bare.startsWith(WORD)) {
            learn(bare.substring(WORD.length()).trim());
        } else {
            return false;
        }
        return true;
    }

    private static void translate(String id, boolean automatic) {
        Heard heard = HEARD.get(id);
        if (heard == null || !IN_FLIGHT.add(id)) return;
        Component original = heard.text;
        ModConfig.TranslationProvider provider = ModConfig.INSTANCE.chatTranslationProvider;
        Translator.Target target = NPCTranslatorClient.target();

        String line = ColorCodes.write(original);
        int speech = speechStart(line);

        NPCTranslatorClient.work(provider, () -> {
            try {
                String answer = ask(line.substring(speech), speech > 0, target, provider);
                Minecraft.getInstance().execute(() -> {
                    if (heard.entry != null) CallLog.translated(heard.entry, ChatBubbleManager.stripColor(answer), target.code());
                    show(id, heard, line.substring(0, speech) + answer, target);
                });
            } catch (TranslateException e) {
                NPCTranslatorClient.LOGGER.warn("Chat translation failed: {}", e.getMessage());
                Minecraft.getInstance().execute(() -> report(e, automatic, id, original));
            } finally {
                Minecraft.getInstance().execute(() -> IN_FLIGHT.remove(id));
            }
        });
    }

    /** Blocking. */
    static String ask(String said, boolean npc, Translator.Target target, ModConfig.TranslationProvider provider) throws TranslateException {
        ModConfig.Dialect dialect = npc && provider != ModConfig.TranslationProvider.GOOGLE ? ModConfig.INSTANCE.dialect : ModConfig.Dialect.PLAIN;
        String language = dialect == ModConfig.Dialect.PLAIN ? target.code() : target.code() + "~" + dialect;
        String known = TranslationDictionary.get(said, language, provider);
        if (known != null) return known;
        String answer = NPCTranslatorClient.TRANSLATOR.npcLine(said, target, provider, dialect).replaceAll("\\R+", " ");
        // NPCs repeat themselves. Players do not, and what they say should not end up in a file.
        if (npc) TranslationDictionary.put(said, answer, language, provider);
        return answer;
    }

    /** The name of the NPC that says this line, or null. */
    static String speaker(String line) {
        int start = speechStart(line);
        if (start == 0) return null;
        String name = line.substring(line.indexOf("[NPC]") + 5, start - 2).replaceAll("§.", "").strip();
        return name.isEmpty() ? null : name;
    }

    /** Where an NPC starts talking. The name before it stays as it is: "Baker" is who to look for, not a word. */
    static int speechStart(String line) {
        int tag = npcTag(line);
        int colon = tag < 0 ? -1 : line.indexOf(": ", tag);
        return colon < 0 || line.substring(colon + 2).isBlank() ? 0 : colon + 2;
    }

    private static void show(String id, Heard heard, String translated, Translator.Target target) {
        Component original = heard.text;
        if (Minecraft.getInstance().player == null) return; // Left the server in the meantime.
        ChatBubbleManager.onTranslationComplete(id, translated);

        ModConfig config = ModConfig.INSTANCE;
        if (config.ttsMode != ModConfig.TtsMode.NPC_ONLY || isNpc(original.getString())) {
            Speech.say(translated, translated.substring(speechStart(translated)), target.code(), speaker(original.getString()));
        }

        MutableComponent tag = Component.translatable("npctranslator.translated", target.code().toUpperCase(Locale.ROOT)).withStyle(clickable(REVERT + id)
                .withColor(ChatFormatting.GREEN)
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("npctranslator.hover_revert"))));
        MutableComponent body = ColorCodes.read(translated);
        firstClickEvent(original).ifPresent(click -> body.withStyle(style -> style.withClickEvent(click)));
        Game.replaceChatLine(line -> hasCommand(line, "/" + TRANSLATE + id), Component.empty().append(tag).append(body).append(config.showOriginal ? original(id, heard) : Component.empty()));
    }

    /** The English under the translation. Every word of it can be clicked. */
    private static Component original(String id, Heard heard) {
        MutableComponent line = Component.literal("\n").withStyle(ChatFormatting.GRAY);
        String[] words = heard.words().split(" ");
        for (int i = 0; i < words.length; i++) {
            if (i > 0) line.append(" ");
            line.append(Component.literal(words[i]).withStyle(clickable(WORD + id + " " + i)
                    .withHoverEvent(new HoverEvent.ShowText(Component.translatable("npctranslator.word.hover")))));
        }
        return line;
    }

    private static void learn(String command) {
        String[] parts = command.split(" ");
        Heard heard = HEARD.get(parts[0]);
        if (heard == null || parts.length != 2 || !parts[1].matches("\\d{1,3}")) return;
        String[] words = heard.words().split(" ");
        int index = Integer.parseInt(parts[1]);
        if (index >= words.length) return;
        WordBook.learn(words[index], heard.words(),
                word -> Game.addChatLine(Component.translatable("npctranslator.word.saved", word.word, word.meaning).withStyle(ChatFormatting.AQUA)),
                error -> Game.addChatLine(NPCTranslatorClient.explain(error).withStyle(ChatFormatting.RED)));
    }

    private static Optional<ClickEvent> firstClickEvent(Component text) {
        return Basics.visit(text, (style, string) -> Optional.ofNullable(style.getClickEvent()));
    }

    /** Whole-command match: "translate_npc 12" must not find the line that holds "translate_npc 123". */
    public static boolean hasCommand(Component text, String command) {
        return Basics.visit(text, (style, string) -> style.getClickEvent() instanceof ClickEvent.RunCommand run && run.command().equals(command)
                ? Optional.of(true) : Optional.empty()).isPresent();
    }

    private static void report(TranslateException error, boolean automatic, String id, Component original) {
        if (automatic && ModConfig.INSTANCE.showTranslateButton) {
            Game.replaceChatLine(line -> hasCommand(line, "/" + TRANSLATE + id), withButton(original, id));
        }
        long now = System.currentTimeMillis();
        if (automatic && now - lastAutoError < QUIET_AFTER_ERROR_MS) return;
        if (automatic) lastAutoError = now;
        Game.addChatLine(NPCTranslatorClient.explain(error).withStyle(ChatFormatting.RED));
    }

    private static void revert(String id) {
        Heard heard = HEARD.get(id);
        if (heard == null) return;
        // The button comes back even when buttons are hidden: without it there is no way to translate again.
        Game.replaceChatLine(line -> hasCommand(line, "/" + REVERT + id), withButton(heard.text, id));
    }
}
