package com.npctranslator.translate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.text.NumberTemplate;
import com.npctranslator.text.SafeFiles;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/** Lines translated so far, per language and engine. The oldest unused lines drop out first. */
public final class TranslationDictionary {

    static final int LIMIT = 6000;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static final Map<String, String> LINES = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > LIMIT;
        }
    };

    private TranslationDictionary() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("npc_translator_dict.json");
    }

    private static String key(String language, TranslationProvider provider, String text) {
        return language + "|" + provider.name() + "|" + text;
    }

    public static synchronized String get(String line, String language, TranslationProvider provider) {
        NumberTemplate template = NumberTemplate.of(line);
        String shared = find(line, template, text -> SharedLines.get(language, text));
        return shared != null ? shared : find(line, template, text -> LINES.get(key(language, provider, text)));
    }

    private static String find(String line, NumberTemplate template, UnaryOperator<String> lines) {
        String exact = lines.apply(line);
        if (exact != null || template.numbers().isEmpty()) return exact;
        String slotted = lines.apply(template.text());
        return slotted == null ? null : template.fill(slotted);
    }

    /** What is remembered for a language, whichever engine translated it. */
    static synchronized Map<String, String> linesIn(String language) {
        Map<String, String> found = new LinkedHashMap<>();
        LINES.forEach((key, translation) -> {
            String[] parts = key.split("\\|", 3);
            if (parts.length == 3 && parts[0].equals(language)) found.put(parts[2], translation);
        });
        return found;
    }

    /** Forgets every line with one of these words in it. */
    static synchronized void forget(Set<String> words) {
        List<String> small = words.stream().map(word -> word.toLowerCase(Locale.ROOT)).toList();
        LINES.keySet().removeIf(key -> {
            // Without the language and the engine, or "de" would forget all German lines.
            String line = key.substring(key.indexOf('|', key.indexOf('|') + 1) + 1).toLowerCase(Locale.ROOT);
            return small.stream().anyMatch(line::contains);
        });
    }

    public static synchronized void put(String line, String translation, String language, TranslationProvider provider) {
        if (line.isBlank() || translation == null || translation.isBlank()) return;
        NumberTemplate template = NumberTemplate.of(line);
        String slotted = template.slotsIn(translation);
        if (slotted != null) {
            LINES.put(key(language, provider, template.text()), slotted);
        } else {
            LINES.put(key(language, provider, line), translation);
        }
    }

    public static synchronized int size() {
        return LINES.size();
    }

    public static synchronized void forgetAll() {
        LINES.clear();
    }

    public static void load() {
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            Map<String, String> saved = GSON.fromJson(Files.readString(file), new TypeToken<Map<String, String>>() { }.getType());
            if (saved == null) return;
            synchronized (TranslationDictionary.class) {
                saved.forEach((key, value) -> {
                    // Files from before 1.6.0 have no language in the key; those lines are unusable.
                    if (value != null && !key.isEmpty() && Character.isLowerCase(key.charAt(0))) LINES.put(key, value);
                });
            }
        } catch (Exception e) {
            SafeFiles.setAside(file);
        }
    }

    public static void save() {
        String json;
        synchronized (TranslationDictionary.class) {
            json = GSON.toJson(LINES);
        }
        SafeFiles.write(file(), json);
    }

    public static void clear() {
        forgetAll();
        try {
            Files.deleteIfExists(file());
        } catch (java.io.IOException ignored) {
            // Nothing to keep; the next save replaces the file.
        }
    }
}
