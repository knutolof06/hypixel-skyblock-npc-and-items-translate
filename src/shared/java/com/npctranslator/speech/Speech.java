package com.npctranslator.speech;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.chat.CallLog;
import com.npctranslator.config.ModConfig;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.LinkedBlockingDeque;

/** Reads lines aloud one after another. */
public final class Speech {

    /**
     * @param text   with the name of who says it
     * @param words  without it
     * @param wanted the player asked for this line, so it is read even if reading aloud is off
     */
    private record Line(String text, String words, String speaker, String language, boolean wanted) {
    }

    /** In a busy lobby a longer queue would still be reading last minute's chat. */
    private static final int WAITING = 12;

    private static final LinkedBlockingDeque<Line> QUEUE = new LinkedBlockingDeque<>(WAITING);
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    /** Who was read last, and when that ended. Only the voice thread uses these: a line in the queue may never be read. */
    private static String talker;
    private static long talkedAt;

    private Speech() {
    }

    public static void start() {
        Thread thread = new Thread(Speech::readAloud, "NPC Translator voice");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * @param line    the whole chat line, with the name of who says it
     * @param words   only what is said
     * @param speaker the NPC who says it, or null
     */
    public static void say(String line, String words, String language, String speaker) {
        if (ModConfig.INSTANCE.enableTts) add(new Line(SpeechText.clean(line), SpeechText.clean(words), speaker, language, false));
    }

    /** Reads a talk from the call log again. */
    public static void repeat(List<String> texts, String language, String speaker) {
        QUEUE.clear();
        for (String text : texts) {
            String clean = SpeechText.clean(text);
            add(new Line(clean, clean, speaker, language, true));
        }
    }

    private static void add(Line line) {
        if (line.text.isEmpty()) return;
        while (!QUEUE.offerLast(line)) QUEUE.pollFirst();
    }

    /** Whether the listener knows who is talking. Hearing the name before every line is tiring. */
    static boolean isKnown(String speaker, long now) {
        return speaker != null && speaker.equals(talker) && now - talkedAt <= CallLog.PAUSE_MS;
    }

    static void heard(String speaker, long now) {
        talker = speaker;
        talkedAt = now;
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    public static void stop() {
        QUEUE.clear();
    }

    private static void readAloud() {
        AudioPlayer player = new AudioPlayer();
        while (true) {
            try {
                Line line = QUEUE.takeFirst();
                String lead = " , , "; // The service clips the first syllable without a short pause.
                float voice = ModConfig.INSTANCE.npcVoices ? SpeechText.voice(line.speaker) : 1;
                for (String part : SpeechText.split(isKnown(line.speaker, now()) ? line.words : line.text)) {
                    ModConfig config = ModConfig.INSTANCE;
                    if (!config.enableTts && !line.wanted) break;
                    byte[] mp3 = fetch(lead + part, line.language);
                    if (mp3 == null) break;
                    player.play(mp3, Math.clamp(config.ttsSpeed * config.ttsPitch * voice, 0.2f, 3.0f));
                    lead = "";
                    // A repeated talk is read without names.
                    heard(line.wanted ? null : line.speaker, now());
                }
            } catch (InterruptedException e) {
                return;
            } catch (IOException | RuntimeException e) {
                NPCTranslatorClient.LOGGER.warn("Could not read a line aloud: {}", e.toString());
            }
        }
    }

    private static byte[] fetch(String text, String language) throws InterruptedException {
        String voice = switch (language) {
            case "he" -> "iw";
            case "jv" -> "jw";
            default -> language;
        };
        String query = URLEncoder.encode(text, StandardCharsets.UTF_8);
        for (String url : List.of(
                "https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=" + voice + "&q=" + query,
                "https://clients5.google.com/translate_tts?ie=UTF-8&client=dict-chrome-ex&tl=" + voice + "&q=" + query)) {
            try {
                HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(6))
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36").GET().build();
                HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
                if (response.statusCode() == 200 && response.body().length > 500) return response.body();
            } catch (IOException ignored) {
                // Try the other address.
            }
        }
        return null;
    }
}
