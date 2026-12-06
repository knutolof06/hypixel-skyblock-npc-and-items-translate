package com.npctranslator.speech;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpeechTextTest {

    @Test
    void longSpeechIsCutIntoPiecesTheServiceAccepts() {
        String text = "Welcome to the village, traveler. ".repeat(20).strip();
        List<String> parts = SpeechText.split(text);
        assertTrue(parts.stream().allMatch(part -> part.length() <= SpeechText.LIMIT && part.endsWith(".")));
        assertEquals(text, String.join(" ", parts));
    }

    @Test
    void textWithoutSpacesStillEnds() {
        assertEquals(3, SpeechText.split("a".repeat(400)).size());
    }

    @Test
    void neverSplitsAnEmojiInHalf() {
        for (String part : SpeechText.split("a" + "😀".repeat(200))) {
            assertTrue(!Character.isLowSurrogate(part.charAt(0)) && !Character.isHighSurrogate(part.charAt(part.length() - 1)));
        }
    }

    @Test
    void doesNotReadTheTagAloud() {
        assertEquals("Bartender: Hello", SpeechText.clean("§e[NPC] §fBartender: Hello"));
    }
}
