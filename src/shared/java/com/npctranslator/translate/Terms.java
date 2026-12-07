package com.npctranslator.translate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.npctranslator.text.SafeFiles;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Words the player wants translated the same way every time, or not at all: an empty translation
 * keeps the English word.
 */
public final class Terms {

    public static final int MAX_LENGTH = 60;
    /** Names a player has to type or look up in English. */
    private static final List<String> SKYBLOCK = List.of("SkyBlock", "Bazaar", "Auction House", "Catacombs", "Dungeon Hub", "Dwarven Mines",
            "Crystal Hollows", "Crimson Isle", "Spider's Den", "Slayer", "Minion", "Jerry");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Pattern SLOT = Pattern.compile("⟦\\s*(\\d{1,3})\\s*⟧");

    /** By language. Replaced whole, never changed: workers read them while the player writes. */
    private static volatile Map<String, Map<String, String>> own = Map.of();
    private static volatile Map<String, Map<String, String>> shared = Map.of();

    private Terms() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("npc_translator_terms.json");
    }

    public static void load() {
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            Map<String, Map<String, String>> saved = GSON.fromJson(Files.readString(file), new TypeToken<Map<String, TreeMap<String, String>>>() { }.getType());
            if (saved == null) return;
            saved.values().removeIf(Objects::isNull);
            saved.values().forEach(terms -> terms.values().removeIf(Objects::isNull));
            own = saved;
        } catch (Exception e) {
            SafeFiles.setAside(file);
        }
    }

    /** The player's own list, without what came from shared files. */
    public static Map<String, String> own(String language) {
        return own.getOrDefault(language, Map.of());
    }

    static void setShared(Map<String, Map<String, String>> terms) {
        if (terms.equals(shared)) return;
        Set<String> changed = Stream.of(shared, terms).flatMap(all -> all.values().stream()).flatMap(each -> each.keySet().stream()).collect(Collectors.toSet());
        shared = terms;
        TranslationDictionary.forget(changed);
    }

    public static void put(String language, String term, String translation) {
        change(language, term, translation);
        save();
    }

    private static void save() {
        SafeFiles.write(file(), GSON.toJson(own));
    }

    public static void remove(String language, String term) {
        put(language, term, null);
    }

    static void change(String language, String term, String translation) {
        Map<String, Map<String, String>> next = new TreeMap<>(own);
        Map<String, String> terms = new TreeMap<>(own(language));
        if (translation == null) terms.remove(term);
        else terms.put(term, translation);
        next.put(language, terms);
        own = next;
        TranslationDictionary.forget(Set.of(term));
    }

    public static void addSkyBlockNames(String language) {
        for (String name : SKYBLOCK) if (!own(language).containsKey(name)) change(language, name, "");
        save();
    }

    /** A term in small letters is found however it is written; "Strength" is only the stat. */
    private static Pattern pattern(String term) {
        boolean anyCase = term.equals(term.toLowerCase(Locale.ROOT));
        // The letter before a word may be a colour code.
        return Pattern.compile("(?:(?<=§[0-9a-fk-orA-FK-OR])|(?<![\\p{L}\\p{N}]))" + Pattern.quote(term) + "(?![\\p{L}\\p{N}])",
                anyCase ? Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE : 0);
    }

    /** Longest first: "Auction House" before "House". */
    private static List<Map.Entry<String, String>> of(String language) {
        Map<String, String> all = new TreeMap<>(shared.getOrDefault(language, Map.of()));
        all.putAll(own(language));
        List<Map.Entry<String, String>> terms = new ArrayList<>(all.entrySet());
        terms.sort(Comparator.comparingInt((Map.Entry<String, String> term) -> term.getKey().length()).reversed());
        return terms;
    }

    /** A text whose terms are covered by marks that Google leaves alone. */
    record Hidden(String text, List<String> words) {
        /** A lost mark would take its word out of the sentence. */
        boolean isWhole(String translated) {
            Set<Integer> marks = SLOT.matcher(translated).results().map(slot -> Integer.parseInt(slot.group(1))).collect(Collectors.toSet());
            return IntStream.range(0, words.size()).allMatch(marks::contains);
        }

        String restore(String translated) {
            return SLOT.matcher(translated).replaceAll(slot -> {
                int index = Integer.parseInt(slot.group(1));
                return index < words.size() ? Matcher.quoteReplacement(words.get(index)) : "";
            });
        }
    }

    static Hidden hide(String text, String language) {
        List<String> words = new ArrayList<>();
        for (Map.Entry<String, String> term : of(language)) {
            text = pattern(term.getKey()).matcher(text).replaceAll(found -> {
                words.add(term.getValue().isBlank() ? found.group() : term.getValue());
                return "⟦" + (words.size() - 1) + "⟧";
            });
        }
        return new Hidden(text, words);
    }

    /** The same wish in words, for engines that understand them and can bend the term to the grammar. */
    static String advice(String text, String language) {
        StringBuilder advice = new StringBuilder();
        for (Map.Entry<String, String> term : of(language)) {
            if (!pattern(term.getKey()).matcher(text).find()) continue;
            advice.append(advice.isEmpty() ? " Fixed terms: " : "; ").append('"').append(term.getKey()).append('"')
                    .append(term.getValue().isBlank() ? " stays in English" : " is always \"" + term.getValue() + "\"");
        }
        return advice.isEmpty() ? "" : advice.append('.').toString();
    }
}
