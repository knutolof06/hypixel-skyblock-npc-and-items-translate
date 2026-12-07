package com.npctranslator.chat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.text.SafeFiles;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.Translator;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/** Words the player wants to learn, each with the sentence it was heard in. Runs on the render thread. */
public final class WordBook {

    /** Gson reads and writes it. */
    public static final class Word {
        public String word = "";
        public String meaning = "";
        public String sentence = "";
        public String language = "";
        /** Right answers in a row. The quiz asks the lowest ones first. */
        public int known;
    }

    /** A question: one word and what it might mean. */
    public record Question(Word word, List<String> meanings) {
    }

    private static final int MEANINGS = 4;
    private static final int MAX_WORDS = 1000;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final List<Word> WORDS = new ArrayList<>();
    private static int version;

    private WordBook() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("npc_translator_words.json");
    }

    public static void load() {
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            List<Word> saved = GSON.fromJson(Files.readString(file), new TypeToken<List<Word>>() { }.getType());
            if (saved == null) return;
            for (Word word : saved) {
                if (word != null && word.word != null && word.meaning != null && word.sentence != null && word.language != null) WORDS.add(word);
            }
        } catch (Exception e) {
            SafeFiles.setAside(file);
        }
    }

    private static void save() {
        version++;
        SafeFiles.write(file(), GSON.toJson(WORDS));
    }

    public static int version() {
        return version;
    }

    /** Newest first. */
    public static List<Word> words(String language) {
        return WORDS.stream().filter(word -> word.language.equals(language)).toList().reversed();
    }

    /** Takes the word out of "(traveler!" and the like. Empty if there is none. */
    public static String bare(String token) {
        return token.replaceAll("^[^\\p{L}]+|[^\\p{L}]+$", "");
    }

    /** Looks the word up and writes it down. A word that is already there is only shown again. */
    public static void learn(String token, String sentence, Consumer<Word> done, Consumer<TranslateException> failed) {
        String bare = bare(token);
        Translator.Target target = NPCTranslatorClient.target();
        if (bare.isEmpty()) return;
        Word known = find(bare, target.code());
        if (known != null) {
            done.accept(known);
            return;
        }
        TranslationProvider provider = ModConfig.INSTANCE.chatTranslationProvider;
        NPCTranslatorClient.work(provider, () -> {
            try {
                Word word = new Word();
                word.word = bare;
                word.meaning = NPCTranslatorClient.TRANSLATOR.meaning(bare, sentence, target, provider).replaceAll("\\R+", " ");
                word.sentence = sentence;
                word.language = target.code();
                Minecraft.getInstance().execute(() -> {
                    if (find(bare, target.code()) == null) add(word);
                    done.accept(word);
                });
            } catch (TranslateException e) {
                Minecraft.getInstance().execute(() -> failed.accept(e));
            }
        });
    }

    /** Null if the word is not in the book. */
    public static Word find(String bare, String language) {
        return WORDS.stream().filter(word -> word.word.equalsIgnoreCase(bare) && word.language.equals(language)).findFirst().orElse(null);
    }

    private static void add(Word word) {
        WORDS.add(word);
        if (WORDS.size() > MAX_WORDS) WORDS.remove(0);
        save();
    }

    public static void erase(Word word) {
        WORDS.remove(word);
        save();
    }

    /** Null if there are not enough words to choose from. */
    public static Question question(String language, Word last, Random random) {
        return question(words(language), last, random);
    }

    static Question question(List<Word> words, Word last, Random random) {
        List<String> others = new ArrayList<>(words.stream().map(word -> word.meaning).distinct().toList());
        if (others.size() < MEANINGS) return null;
        List<Word> shuffled = new ArrayList<>(words);
        Collections.shuffle(shuffled, random);
        Word asked = shuffled.stream().filter(word -> word != last).min(Comparator.comparingInt(word -> word.known)).orElseThrow();
        others.remove(asked.meaning);
        Collections.shuffle(others, random);
        List<String> meanings = new ArrayList<>(others.subList(0, MEANINGS - 1));
        meanings.add(random.nextInt(MEANINGS), asked.meaning);
        return new Question(asked, meanings);
    }

    public static boolean answer(Word word, String meaning) {
        boolean right = word.meaning.equals(meaning);
        word.known = right ? word.known + 1 : 0;
        save();
        return right;
    }
}
