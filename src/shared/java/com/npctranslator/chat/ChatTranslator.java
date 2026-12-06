package com.npctranslator.chat;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.chatbubble.ChatBubbleManager;
import com.npctranslator.config.ModConfig;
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

    /** Chat keeps 100 lines; anything older cannot be clicked any more. */
    private static final int REMEMBERED = 400;
    private static final long QUIET_AFTER_ERROR_MS = 30_000;
    /** When chat runs faster than the engine, the rest gets a button instead of eating the player's quota. */
    private static final int AUTO_QUEUE = 12;

    private static final Map<String, Component> ORIGINALS = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Component> eldest) {
            return size() > REMEMBERED;
        }
    });
    private static final Set<String> IN_FLIGHT = new HashSet<>();
    private static int lastId;
    private static long lastAutoError;

    private ChatTranslator() {
    }

    public static boolean isNpc(String text) {
        return text.contains("[NPC]");
    }

    public static Component onMessage(Component text, boolean overlay) {
        ModConfig config = ModConfig.INSTANCE;
        if (!config.enabled || overlay || isOurs(text)) return text;
        String plain = text.getString();
        if (plain.trim().length() < 2) return text;

        String id = String.valueOf(++lastId);
        ORIGINALS.put(id, text.copy());
        ChatBubbleManager.onChatMessage(id, plain);

        boolean npc = isNpc(plain);
        if (config.autoTranslateChat && (npc || !config.onlyTranslateNpcChat) && IN_FLIGHT.size() < AUTO_QUEUE) {
            translate(id, true);
            // An invisible mark, so the finished translation finds this line again.
            return Component.empty().append(text.copy()).append(Component.literal("​").withStyle(clickable(TRANSLATE + id)));
        }
        if (config.ttsMode == ModConfig.TtsMode.ALL_CHAT || (config.ttsMode == ModConfig.TtsMode.NPC_ONLY && npc)) {
            Speech.say(plain, "en");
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
        } else {
            return false;
        }
        return true;
    }

    private static void translate(String id, boolean automatic) {
        Component original = ORIGINALS.get(id);
        if (original == null || !IN_FLIGHT.add(id)) return;
        ModConfig.TranslationProvider provider = ModConfig.INSTANCE.chatTranslationProvider;
        Translator.Target target = NPCTranslatorClient.target();

        String line = ColorCodes.write(original);
        int speech = speechStart(line);

        NPCTranslatorClient.WORKERS.execute(() -> {
            try {
                String said = line.substring(speech);
                String known = TranslationDictionary.get(said, target.code(), provider);
                String answer = known != null ? known
                        : NPCTranslatorClient.TRANSLATOR.chatLine(said, target, provider).replaceAll("\\R+", " ");
                // NPCs repeat themselves. Players do not, and what they say should not end up in a file.
                if (known == null && speech > 0) TranslationDictionary.put(said, answer, target.code(), provider);
                Minecraft.getInstance().execute(() -> show(id, original, line.substring(0, speech) + answer, target));
            } catch (TranslateException e) {
                NPCTranslatorClient.LOGGER.warn("Chat translation failed: {}", e.getMessage());
                Minecraft.getInstance().execute(() -> report(e, automatic, id, original));
            } finally {
                Minecraft.getInstance().execute(() -> IN_FLIGHT.remove(id));
            }
        });
    }

    /** Where an NPC starts talking. The name before it stays as it is: "Baker" is who to look for, not a word. */
    static int speechStart(String line) {
        int tag = line.indexOf("[NPC]");
        int colon = tag < 0 ? -1 : line.indexOf(": ", tag);
        return colon < 0 || line.substring(colon + 2).isBlank() ? 0 : colon + 2;
    }

    private static void show(String id, Component original, String translated, Translator.Target target) {
        if (Minecraft.getInstance().player == null) return; // Left the server in the meantime.
        ChatBubbleManager.onTranslationComplete(id, translated);

        ModConfig config = ModConfig.INSTANCE;
        if (config.ttsMode != ModConfig.TtsMode.NPC_ONLY || isNpc(original.getString())) Speech.say(translated, target.code());

        MutableComponent tag = Component.translatable("npctranslator.translated", target.code().toUpperCase(Locale.ROOT)).withStyle(clickable(REVERT + id)
                .withColor(ChatFormatting.GREEN)
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("npctranslator.hover_revert"))));
        MutableComponent body = ColorCodes.read(translated);
        firstClickEvent(original).ifPresent(click -> body.withStyle(style -> style.withClickEvent(click)));
        Game.replaceChatLine(line -> hasCommand(line, "/" + TRANSLATE + id), Component.empty().append(tag).append(body));
    }

    private static Optional<ClickEvent> firstClickEvent(Component text) {
        return text.visit((style, string) -> Optional.ofNullable(style.getClickEvent()), Style.EMPTY);
    }

    /** Whole-command match: "translate_npc 12" must not find the line that holds "translate_npc 123". */
    public static boolean hasCommand(Component text, String command) {
        return text.visit((style, string) -> style.getClickEvent() instanceof ClickEvent.RunCommand run && run.command().equals(command)
                ? Optional.of(true) : Optional.empty(), Style.EMPTY).isPresent();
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
        Component original = ORIGINALS.get(id);
        if (original == null) return;
        // The button comes back even when buttons are hidden: without it there is no way to translate again.
        Game.replaceChatLine(line -> hasCommand(line, "/" + REVERT + id), withButton(original, id));
    }
}
