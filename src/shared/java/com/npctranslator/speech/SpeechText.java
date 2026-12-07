package com.npctranslator.speech;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Prepares chat lines for the voice service, which refuses anything over 200 characters. */
public final class SpeechText {

    static final int LIMIT = 180;

    private SpeechText() {
    }

    public static String clean(String text) {
        return text.replaceAll("§[0-9a-fk-rA-FK-R]", "").strip().replaceFirst("^\\[[^\\]]*\\]", "").strip();
    }

    /** How fast, and so how high, a character speaks. The same name always gets the same voice. */
    public static float voice(String speaker) {
        if (speaker == null) return 1;
        int hash = speaker.strip().toLowerCase(Locale.ROOT).hashCode() * 0x9E3779B9;
        return 0.82f + (hash >>> 28) * 0.026f;
    }

    /** Splits at sentence ends first, then commas, then spaces, so a pause falls where a reader would make one. */
    public static List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        String rest = text.strip();
        while (rest.length() > LIMIT) {
            int cut = lastOf(rest, ".!?…。！？؟");
            if (cut < LIMIT / 3) cut = lastOf(rest, ",;:、，،");
            if (cut < LIMIT / 3) cut = lastOf(rest, " ");
            if (cut < 1) cut = Character.isHighSurrogate(rest.charAt(LIMIT - 1)) ? LIMIT - 1 : LIMIT;
            parts.add(rest.substring(0, cut).strip());
            rest = rest.substring(cut).strip();
        }
        if (!rest.isEmpty()) parts.add(rest);
        return parts;
    }

    /** Position just after the last of these characters inside the limit, or 0. */
    private static int lastOf(String text, String characters) {
        for (int i = LIMIT - 1; i > 0; i--) {
            if (characters.indexOf(text.charAt(i)) >= 0) return i + 1;
        }
        return 0;
    }
}
