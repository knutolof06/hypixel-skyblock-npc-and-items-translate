package com.npctranslator.speech;

import com.npctranslator.NPCTranslatorClient;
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

    /** @param wanted the player asked for this line, so it is read even if reading aloud is off */
    private record Line(String text, String language, float voice, boolean wanted) {
    }

    /** In a busy lobby a longer queue would still be reading last minute's chat. */
    private static final int WAITING = 12;

    private static final LinkedBlockingDeque<Line> QUEUE = new LinkedBlockingDeque<>(WAITING);
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();

    private Speech() {
    }

    public static void start() {
        Thread thread = new Thread(Speech::readAloud, "NPC Translator voice");
        thread.setDaemon(true);
        thread.start();
    }

    /** @param speaker the NPC who says it, or null */
    public static void say(String text, String language, String speaker) {
        if (ModConfig.INSTANCE.enableTts) add(text, language, speaker, false);
    }

    /** Reads a talk from the call log again. */
    public static void repeat(List<String> texts, String language, String speaker) {
        QUEUE.clear();
        for (String text : texts) add(text, language, speaker, true);
    }

    private static void add(String text, String language, String speaker, boolean wanted) {
        String clean = SpeechText.clean(text);
        if (clean.isEmpty()) return;
        Line line = new Line(clean, language, ModConfig.INSTANCE.npcVoices ? SpeechText.voice(speaker) : 1, wanted);
        while (!QUEUE.offerLast(line)) QUEUE.pollFirst();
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
                for (String part : SpeechText.split(line.text)) {
                    ModConfig config = ModConfig.INSTANCE;
                    if (!config.enableTts && !line.wanted) break;
                    byte[] mp3 = fetch(lead + part, line.language);
                    if (mp3 == null) break;
                    player.play(mp3, Math.clamp(config.ttsSpeed * config.ttsPitch * line.voice, 0.2f, 3.0f));
                    lead = "";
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
