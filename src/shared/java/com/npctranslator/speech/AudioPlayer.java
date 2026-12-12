package com.npctranslator.speech;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.platform.Game;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Plays an MP3 with what the operating system already has, and returns when it ends. */
final class AudioPlayer {

    enum Outcome { PLAYED, FAILED, NOT_INSTALLED }

    private Method invokeInt;
    private Constructor<?> wideString;
    private Object mciSendString;
    private boolean searched;
    private boolean warned;

    void play(byte[] mp3, float rate) throws IOException, InterruptedException {
        Path file = Files.createTempFile("npctts_", ".mp3");
        try {
            Files.write(file, mp3);
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (os.contains("win")) {
                windows(file, rate);
            } else if (os.contains("mac")) {
                run(List.of("/usr/bin/afplay", "-r", String.format(Locale.ROOT, "%.2f", Math.clamp(rate, 0.5f, 2.0f)), file.toString()));
            } else {
                linux(file, rate);
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private void linux(Path file, float rate) throws InterruptedException {
        // Speed and tone change together, as they do on Windows.
        float clamped = Math.clamp(rate, 0.5f, 2.0f);
        String speed = String.format(Locale.ROOT, "%.2f", clamped);
        String filter = "aresample=44100,asetrate=" + Math.round(44100 * clamped);
        boolean installed = false;
        for (List<String> player : List.of(
                List.of("ffplay", "-nodisp", "-autoexit", "-loglevel", "quiet", "-af", filter, file.toString()),
                List.of("mpv", "--no-video", "--really-quiet", "--audio-pitch-correction=no", "--speed=" + speed, file.toString()),
                List.of("play", "-q", file.toString(), "speed", speed))) {
            Outcome outcome = run(player);
            if (outcome == Outcome.PLAYED) return;
            installed |= outcome == Outcome.FAILED;
        }
        if (installed) NPCTranslatorClient.LOGGER.warn("The sound player could not play the voice clip");
        else warn();
    }

    /** Silence would look like a broken mod. Once per game is enough. */
    private void warn() {
        if (warned) return;
        warned = true;
        NPCTranslatorClient.LOGGER.warn("Reading aloud needs ffplay, mpv or play, and none of them is installed");
        Minecraft.getInstance().execute(() -> Game.addChatLine(Component.translatable("npctranslator.error.no_player").withStyle(ChatFormatting.RED)));
    }

    static Outcome run(List<String> command) throws InterruptedException {
        try {
            Process process = new ProcessBuilder(new ArrayList<>(command))
                    .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            try {
                return process.waitFor(90, TimeUnit.SECONDS) && process.exitValue() == 0 ? Outcome.PLAYED : Outcome.FAILED;
            } finally {
                process.destroyForcibly();
            }
        } catch (IOException e) {
            return Outcome.NOT_INSTALLED;
        }
    }

    // ---- Windows: the Multimedia Control Interface, through the JNA that ships with Minecraft

    private void windows(Path file, float rate) {
        mci("close npctts");
        int opened = mci("open \"" + file + "\" type mpegvideo alias npctts");
        if (opened != 0) {
            NPCTranslatorClient.LOGGER.warn("Windows could not open the voice clip (MCI code {})", opened);
            return;
        }
        mci("set npctts speed " + Math.round(rate * 1000));
        mci("play npctts wait");
        mci("close npctts");
    }

    private int mci(String command) {
        if (!searched) {
            searched = true;
            try {
                Class<?> function = Class.forName("com.sun.jna.Function");
                invokeInt = function.getMethod("invokeInt", Object[].class);
                wideString = Class.forName("com.sun.jna.WString").getConstructor(String.class);
                mciSendString = function.getMethod("getFunction", String.class, String.class).invoke(null, "winmm", "mciSendStringW");
            } catch (ReflectiveOperationException | LinkageError e) {
                NPCTranslatorClient.LOGGER.warn("Voice playback is unavailable: {}", e.toString());
            }
        }
        if (mciSendString == null) return -1;
        try {
            return (Integer) invokeInt.invoke(mciSendString, (Object) new Object[]{wideString.newInstance(command), null, 0, null});
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }
}
