package com.npctranslator.translate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.text.SafeFiles;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Translations that friends pass around as files. They win over the engines and stay until the
 * file is taken out of the folder. The files come from other people, so nothing in them is trusted.
 */
public final class SharedLines {

    private static final long MAX_BYTES = 5_000_000;
    private static final int MAX_LINES = 20_000;
    private static final int MAX_LENGTH = 1000;
    /** Every term is looked for in every line. */
    private static final int MAX_TERMS = 300;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** What is in a file. Gson fills it. */
    static final class Sheet {
        String language;
        Map<String, String> terms;
        Map<String, String> lines;
    }

    public record Entry(String name, String language, int lines, int terms) {
    }

    static volatile Map<String, Map<String, String>> lines = Map.of();
    private static volatile List<Entry> entries = List.of();

    private SharedLines() {
    }

    public static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("npc_translator_shared");
    }

    public static boolean makeFolder() {
        try {
            Files.createDirectories(folder());
            return true;
        } catch (IOException e) {
            NPCTranslatorClient.LOGGER.warn("Could not create the shared folder: {}", e.toString());
            return false;
        }
    }

    public static List<Entry> entries() {
        return entries;
    }

    /** @param language may end in a dialect, "tr~STREET"; a friend's line counts in all of them */
    static String get(String language, String text) {
        return lines.getOrDefault(language.replaceFirst("~.*", ""), Map.of()).get(text);
    }

    /** Reads every file in the folder again. */
    public static void load() {
        Map<String, Map<String, String>> allLines = new HashMap<>();
        Map<String, Map<String, String>> allTerms = new HashMap<>();
        List<Entry> found = new ArrayList<>();
        for (Path file : files()) {
            Sheet sheet = read(file);
            if (sheet == null) continue;
            allLines.computeIfAbsent(sheet.language, language -> new HashMap<>()).putAll(sheet.lines);
            allTerms.computeIfAbsent(sheet.language, language -> new HashMap<>()).putAll(sheet.terms);
            found.add(new Entry(file.getFileName().toString(), sheet.language, sheet.lines.size(), sheet.terms.size()));
        }
        lines = allLines;
        entries = List.copyOf(found);
        Terms.setShared(allTerms);
    }

    private static List<Path> files() {
        if (!Files.isDirectory(folder())) return List.of();
        try (Stream<Path> inside = Files.list(folder())) {
            return inside.filter(file -> file.getFileName().toString().endsWith(".json") && Files.isRegularFile(file)).sorted().toList();
        } catch (IOException e) {
            NPCTranslatorClient.LOGGER.warn("Could not look into the shared folder: {}", e.toString());
            return List.of();
        }
    }

    private static Sheet read(Path file) {
        try {
            if (Files.size(file) > MAX_BYTES) return null;
            return check(GSON.fromJson(Files.readString(file), Sheet.class));
        } catch (IOException | RuntimeException e) {
            NPCTranslatorClient.LOGGER.warn("{} is not a shared translation file", file.getFileName());
            return null;
        }
    }

    /** Null if this is no translation file. */
    static Sheet check(Sheet sheet) {
        if (sheet == null || sheet.language == null || !sheet.language.matches("[a-zA-Z-]{2,12}")) return null;
        sheet.lines = clean(sheet.lines, MAX_LINES, MAX_LENGTH, false);
        sheet.terms = clean(sheet.terms, MAX_TERMS, Terms.MAX_LENGTH, true);
        return sheet.lines.isEmpty() && sheet.terms.isEmpty() ? null : sheet;
    }

    private static Map<String, String> clean(Map<String, String> raw, int most, int longest, boolean mayBeEmpty) {
        Map<String, String> clean = new TreeMap<>();
        if (raw == null) return clean;
        raw.forEach((text, translation) -> {
            if (translation == null || text.codePoints().noneMatch(Character::isLetter) || text.length() > longest || translation.length() > longest) return;
            if (translation.isBlank() && !mayBeEmpty || clean.size() >= most) return;
            // Only the marks of NumberTemplate may stay.
            clean.put(text, translation.replaceAll("[\\p{Cntrl}&&[^\u0001\u0002]]", " "));
        });
        return clean;
    }

    /** Takes in a file that was dropped on the book. False if it is no translation file. */
    public static boolean take(Path dropped) {
        Sheet sheet = read(dropped);
        if (sheet == null) return false;
        String name = dropped.getFileName().toString().replaceAll("[^\\p{L}\\p{N} ._-]", "_");
        return write(folder().resolve(name.endsWith(".json") ? name : name + ".json"), sheet);
    }

    /** Writes what was learned on this server, and the player's own terms, to a file for others. */
    public static Path export(String language) {
        Sheet sheet = new Sheet();
        sheet.language = language;
        sheet.terms = new TreeMap<>(Terms.own(language));
        sheet.lines = new TreeMap<>(TranslationDictionary.linesIn(language));
        // Not in the folder itself: the player's own lines should keep following the engines.
        Path file = folder().resolve("export").resolve("npc-" + language + "-" + LocalDate.now() + ".json");
        return check(sheet) != null && write(file, sheet) ? file : null;
    }

    private static boolean write(Path file, Sheet sheet) {
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            NPCTranslatorClient.LOGGER.warn("Could not create the shared folder: {}", e.toString());
            return false;
        }
        SafeFiles.write(file, GSON.toJson(sheet));
        return Files.exists(file);
    }
}
