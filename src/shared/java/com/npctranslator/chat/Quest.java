package com.npctranslator.chat;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.platform.Game;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.Translator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Finds out what an NPC wants from the player. */
public final class Quest {

    /** Two sentences are still a note; more would be the talk again. */
    private static final int SENTENCES = 2;
    private static final Pattern SENTENCE = Pattern.compile("(?<=[.!?])\\s+");
    private static final Pattern ORDER = Pattern.compile("\\b(?:bring|collect|gather|get|find|fetch|kill|slay|defeat|talk|speak|go|visit|craft|buy|sell|mine|farm|harvest|catch|"
            + "deliver|give|come back|return|reach|use|place|chop|fish|look for|head|complete|obtain|equip|upgrade|take|break|click|try)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern STRONG = Pattern.compile("\\d|\\b(?:you (?:need|have|must|should)|i need|please|could you|can you|first|then)\\b", Pattern.CASE_INSENSITIVE);

    private Quest() {
    }

    /** The sentences that sound like a job, in the order they were said. */
    static List<String> orders(List<String> said) {
        List<String> sentences = new ArrayList<>();
        for (String line : said) sentences.addAll(List.of(SENTENCE.split(line.replaceAll("§.", "").strip())));
        // "Did you find it?" and "I could not find it." are no orders.
        List<String> orders = sentences.stream().filter(sentence -> ORDER.matcher(sentence).find()
                && (STRONG.matcher(sentence).find() || ORDER.matcher(sentence).lookingAt())).toList();
        return orders.size() <= SENTENCES ? orders : orders.subList(orders.size() - SENTENCES, orders.size());
    }

    /** Google cannot sum up, so another engine does it if the player has one. Not one that costs money: nobody chose it for this. */
    static TranslationProvider engine(ModConfig config) {
        if (config.chatTranslationProvider != TranslationProvider.GOOGLE) return config.chatTranslationProvider;
        for (TranslationProvider provider : TranslationProvider.values()) {
            if (provider != TranslationProvider.GOOGLE && config.isReady(provider) && !config.isPaid(provider)) return provider;
        }
        return TranslationProvider.GOOGLE;
    }

    /** Writes the task into the call. An empty one means there is nothing to do. */
    public static void ask(CallLog.Call call, Consumer<TranslateException> failed, Runnable done) {
        List<String> said = call.lines.stream().map(line -> line.said).toList();
        Translator.Target target = NPCTranslatorClient.target();
        TranslationProvider provider = engine(ModConfig.INSTANCE);
        NPCTranslatorClient.work(provider, () -> {
            try {
                String task = find(said, target, provider);
                Minecraft.getInstance().execute(() -> {
                    CallLog.summed(call, task, target.code());
                    done.run();
                });
            } catch (TranslateException e) {
                Minecraft.getInstance().execute(() -> failed.accept(e));
            }
        });
    }

    private static String find(List<String> said, Translator.Target target, TranslationProvider provider) throws TranslateException {
        Translator translator = NPCTranslatorClient.TRANSLATOR;
        if (provider != TranslationProvider.GOOGLE) {
            try {
                String talk = said.stream().map(line -> line.replaceAll("§.", "")).collect(Collectors.joining("\n"));
                String task = translator.task(talk, target, provider).replaceAll("\\R+", " ");
                return task.matches("[-–—.\\s]*") ? "" : task;
            } catch (TranslateException e) {
                NPCTranslatorClient.LOGGER.warn("Could not sum up: {}", e.getMessage());
            }
        }
        List<String> orders = orders(said);
        return orders.isEmpty() ? "" : translator.chatLine(String.join(" ", orders), target, TranslationProvider.GOOGLE).replaceAll("\\R+", " ");
    }

    static void announce(CallLog.Call call) {
        ModConfig config = ModConfig.INSTANCE;
        if (config.isPaid(engine(config)) && !Allowance.AUTOMATIC.take(0, System.currentTimeMillis())) return;
        ask(call, error -> NPCTranslatorClient.LOGGER.warn("No quest note: {}", error.getMessage()), () -> {
            if (call.task.isEmpty() || Minecraft.getInstance().player == null) return;
            Game.addChatLine(Component.translatable("npctranslator.quest", call.speaker, call.task).withStyle(ChatFormatting.GOLD));
        });
    }
}
