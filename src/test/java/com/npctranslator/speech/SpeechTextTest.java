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

    @Test
    void everyNameHasAVoiceOfItsOwn() {
        assertEquals(1, SpeechText.voice(null));
        assertEquals(SpeechText.voice("Jerry"), SpeechText.voice(" jerry"));
        assertTrue(List.of("Jerry", "Bartender", "Elizabeth", "Maddox", "Rusty").stream().map(SpeechText::voice).distinct().count() > 3);
        for (int i = 0; i < 1000; i++) assertTrue(SpeechText.voice("npc" + i) > 0.8f && SpeechText.voice("npc" + i) < 1.25f);
    }
}
