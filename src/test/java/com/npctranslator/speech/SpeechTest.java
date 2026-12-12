package com.npctranslator.speech;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpeechTest {

    @Test
    void theNameIsReadOnceInATalk() {
        Speech.heard(null, 0);
        assertFalse(Speech.isKnown("Karles", 0));
        // Not read yet, so the next line still needs the name.
        assertFalse(Speech.isKnown("Karles", 1000));
        Speech.heard("Karles", 1000);
        assertTrue(Speech.isKnown("Karles", 2000));
        assertTrue(Speech.isKnown("Karles", 61_000));
    }

    @Test
    void theNameIsReadAgainWhenSomebodyElseSpokeOrAfterALongPause() {
        Speech.heard("Karles", 0);
        assertFalse(Speech.isKnown("Karles", 60_001));
        assertFalse(Speech.isKnown("Jerry", 1000));
        Speech.heard("Jerry", 1000);
        assertFalse(Speech.isKnown("Karles", 2000));
    }

    @Test
    void aPlayerIsNeverKnown() {
        Speech.heard(null, 0);
        assertFalse(Speech.isKnown(null, 1000));
    }
}
