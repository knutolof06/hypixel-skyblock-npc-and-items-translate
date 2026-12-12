package com.npctranslator.chat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.text.SafeFiles;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.Translator;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** What NPCs said today. Players are never written down. Everything here runs on the render thread. */
public final class CallLog {

    /** One NPC talking until it falls silent. Gson reads and writes it. */
    public static final class Call {
        public long time;
        public String speaker = "";
        public List<Line> lines = new ArrayList<>();
        /** What the NPC wants, once somebody asked. */
        public String task;
        public String taskLanguage;
        private transient long lastHeard;
        private transient boolean summed;

        public boolean hasTask(String code) {
            return task != null && code.equals(taskLanguage);
        }

        public boolean matches(String search) {
            return search.isBlank() || text().toLowerCase(Locale.ROOT).contains(search.strip().toLowerCase(Locale.ROOT));
        }

        private String text() {
            StringBuilder text = new StringBuilder(speaker);
            for (Line line : lines) text.append('\n').append(line.said).append('\n').append(line.translated);
            return text.toString();
        }
    }

    public static final class Line {
        public String said = "";
        public String translated = "";
        /** The language of the translation. */
        public String language = "";
        private transient boolean asked;

        public boolean isIn(String code) {
            return !translated.isEmpty() && language.equals(code);
        }
    }

    private static final int MAX_CALLS = 300;
    private static final int MAX_LINES = 60;
    private static final int MAX_LENGTH = 1000;
    /** After this much silence an NPC starts a new talk. */
    public static final long PAUSE_MS = 60_000;
    /** An NPC that says nothing for this long has finished. */
    private static final long SILENCE_MS = 5000;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static final List<Call> CALLS = new ArrayList<>();
    private static int version;

    private CallLog() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("npc_translator_calls.json");
    }

    public static void load() {
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            List<Call> saved = GSON.fromJson(Files.readString(file), new TypeToken<List<Call>>() { }.getType());
            if (saved == null) return;
            for (Call call : saved) {
                if (call == null || call.speaker == null || call.speaker.isBlank() || call.lines == null || call.lines.contains(null)) continue;
                call.lines.removeIf(line -> line.said == null || line.translated == null || line.language == null);
                if (!call.lines.isEmpty() && isToday(call)) CALLS.add(call);
            }
        } catch (Exception e) {
            SafeFiles.setAside(file);
        }
    }

    public static void save() {
        CALLS.removeIf(call -> !isToday(call));
        SafeFiles.write(file(), GSON.toJson(CALLS));
    }

    private static boolean isToday(Call call) {
        return LocalDate.ofInstant(Instant.ofEpochMilli(call.time), ZoneId.systemDefault()).equals(LocalDate.now());
    }

    /** Goes up with every change, so the book knows when to turn the page anew. */
    public static int version() {
        return version;
    }

    /** Newest first. */
    public static List<Call> calls() {
        return CALLS.stream().filter(CallLog::isToday).toList().reversed();
    }

    /** Null if this is too long for something an NPC says. */
    static Line hear(String speaker, String said) {
        if (speaker.length() + said.length() > MAX_LENGTH) return null;
        long now = System.currentTimeMillis();
        Call call = CALLS.isEmpty() ? null : CALLS.get(CALLS.size() - 1);
        if (call == null || !call.speaker.equals(speaker) || now - call.lastHeard > PAUSE_MS || call.lines.size() >= MAX_LINES) {
            call = new Call();
            call.time = now;
            call.speaker = speaker;
            CALLS.add(call);
            if (CALLS.size() > MAX_CALLS) CALLS.remove(0);
        }
        call.lastHeard = now;
        call.task = null;
        call.summed = false;
        Line line = new Line();
        line.said = said;
        call.lines.add(line);
        version++;
        return line;
    }

    static void translated(Line line, String translation, String language) {
        line.translated = translation;
        line.language = language;
        version++;
    }

    static void summed(Call call, String task, String language) {
        call.task = task;
        call.taskLanguage = language;
        version++;
    }

    /** Asks for the lines of a call that are not translated into the player's language yet. */
    public static void translate(Call call, Consumer<TranslateException> failed) {
        Translator.Target target = NPCTranslatorClient.target();
        List<Line> missing = call.lines.stream().filter(line -> !line.asked && !line.isIn(target.code())).toList();
        if (missing.isEmpty()) return;
        missing.forEach(line -> line.asked = true);
        ModConfig.TranslationProvider provider = ModConfig.INSTANCE.chatTranslationProvider;
        NPCTranslatorClient.work(provider, () -> {
            try {
                for (Line line : missing) {
                    String answer = ChatTranslator.ask(line.said, true, target, provider);
                    Minecraft.getInstance().execute(() -> translated(line, answer, target.code()));
                }
            } catch (TranslateException e) {
                Minecraft.getInstance().execute(() -> failed.accept(e));
            } finally {
                Minecraft.getInstance().execute(() -> missing.forEach(line -> line.asked = false));
            }
        });
    }

    /** Once a second: has an NPC just finished a long talk? */
    public static void tick() {
        if (!ModConfig.INSTANCE.enabled || !ModConfig.INSTANCE.questNotes || CALLS.isEmpty()) return;
        Call call = CALLS.get(CALLS.size() - 1);
        boolean finished = call.lastHeard > 0 && System.currentTimeMillis() - call.lastHeard > SILENCE_MS;
        if (!finished || call.summed || call.lines.size() < 2) return;
        call.summed = true;
        Quest.announce(call);
    }
}
