package com.npctranslator.translate;

import com.npctranslator.config.ModConfig.TranslationProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TranslationDictionaryTest {

    private static final TranslationProvider GOOGLE = TranslationProvider.GOOGLE;

    @BeforeEach
    void empty() {
        TranslationDictionary.forgetAll();
    }

    @Test
    void languagesAndEnginesDoNotMix() {
        TranslationDictionary.put("Sword", "Kılıç", "tr", GOOGLE);
        assertEquals("Kılıç", TranslationDictionary.get("Sword", "tr", GOOGLE));
        assertNull(TranslationDictionary.get("Sword", "de", GOOGLE));
        assertNull(TranslationDictionary.get("Sword", "tr", TranslationProvider.GROQ));
    }

    @Test
    void aNewPriceNeedsNoNewRequest() {
        TranslationDictionary.put("§7Price: §61,204 coins", "§7Fiyat: §61,204 jeton", "tr", GOOGLE);
        assertEquals("§7Fiyat: §69,999 jeton", TranslationDictionary.get("§7Price: §69,999 coins", "tr", GOOGLE));
    }

    @Test
    void stopsGrowing() {
        for (int i = 0; i < TranslationDictionary.LIMIT + 50; i++) {
            TranslationDictionary.put("line " + "x".repeat(i % 100) + Integer.toString(i, 36).replaceAll("\\d", "q") + i % 7 + " " + i % 7, "t", "tr", GOOGLE);
        }
        assertEquals(true, TranslationDictionary.size() <= TranslationDictionary.LIMIT);
    }
}
