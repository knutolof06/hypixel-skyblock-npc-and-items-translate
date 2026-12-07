package com.npctranslator.translate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TermsTest {

    @BeforeEach
    void write() {
        Terms.change("tr", "Auction House", "");
        Terms.change("tr", "House", "Ev");
        Terms.change("tr", "Strength", "Güç");
        Terms.change("tr", "coins", "jeton");
    }

    @AfterEach
    void erase() {
        for (String term : Terms.own("tr").keySet().toArray(new String[0])) Terms.change("tr", term, null);
        Terms.setShared(Map.of());
    }

    private static String through(String text) {
        Terms.Hidden hidden = Terms.hide(text, "tr");
        return hidden.restore(hidden.text());
    }

    @Test
    void termsAreCoveredAndPutBack() {
        assertEquals("⟦1⟧ in the ⟦0⟧", Terms.hide("House in the Auction House", "tr").text());
        assertEquals("Ev in the Auction House", through("House in the Auction House"));
        assertEquals("Auction House'da", Terms.hide("in the Auction House", "tr").restore("⟦ 0 ⟧'da"));
    }

    @Test
    void aTermMayStandRightAfterAColourCode() {
        assertEquals("§cGüç: §a+5", through("§cStrength: §a+5"));
    }

    @Test
    void onlyWholeWordsCount() {
        assertEquals("Houses and strength", through("Houses and strength"));
        assertEquals("5 jeton", through("5 Coins"));
    }

    @Test
    void enginesThatUnderstandAreTold() {
        assertEquals(" Fixed terms: \"Auction House\" stays in English; \"House\" is always \"Ev\".", Terms.advice("The Auction House", "tr"));
        assertEquals("", Terms.advice("Hello", "tr"));
        assertEquals("", Terms.advice("The Auction House", "de"));
    }

    @Test
    void ownTermsWinOverSharedOnes() {
        Terms.setShared(Map.of("tr", Map.of("House", "Konak", "Village", "Köy")));
        assertEquals("Ev, Köy", through("House, Village"));
    }

    @Test
    void newSharedTermsForgetOldTranslations() {
        TranslationDictionary.forgetAll();
        TranslationDictionary.put("The Village", "Kasaba", "tr", com.npctranslator.config.ModConfig.TranslationProvider.GOOGLE);
        TranslationDictionary.put("The Farm", "Çiftlik", "tr", com.npctranslator.config.ModConfig.TranslationProvider.GOOGLE);
        Terms.setShared(Map.of("tr", Map.of("Village", "Köy")));
        assertEquals(1, TranslationDictionary.size());
    }

    @Test
    void aTermIsNotLookedForInTheLanguage() {
        TranslationDictionary.forgetAll();
        TranslationDictionary.put("Hello", "Merhaba", "tr", com.npctranslator.config.ModConfig.TranslationProvider.GOOGLE);
        Terms.change("tr", "tr", "");
        Terms.change("tr", "google", "");
        assertEquals(1, TranslationDictionary.size());
    }

    @Test
    void aLostMarkIsNoticed() {
        Terms.Hidden hidden = Terms.hide("House in the Auction House", "tr");
        assertTrue(hidden.isWhole("⟦ 0 ⟧ içinde ⟦1⟧"));
        assertFalse(hidden.isWhole("⟦0⟧ içinde"));
    }

    @Test
    void aNewTermForgetsOldTranslations() {
        TranslationDictionary.forgetAll();
        TranslationDictionary.put("The Village", "Kasaba", "tr", com.npctranslator.config.ModConfig.TranslationProvider.GOOGLE);
        Terms.change("tr", "Village", "Köy");
        assertEquals(0, TranslationDictionary.size());
        assertTrue(Terms.own("tr").containsKey("Village"));
    }
}
