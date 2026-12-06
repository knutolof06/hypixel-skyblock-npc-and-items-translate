package com.npctranslator.text;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NumberTemplateTest {

    @Test
    void leavesColourCodesAlone() {
        assertEquals(List.of("1,204"), NumberTemplate.of("§71,204 §6coins").numbers());
    }

    @Test
    void aChangedPriceGivesTheSameTemplate() {
        assertEquals(NumberTemplate.of("§7Price: §61,204 coins").text(), NumberTemplate.of("§7Price: §61,310.5 coins").text());
    }

    @Test
    void followsNumbersThatSwapPlacesInTheTranslation() {
        String slotted = NumberTemplate.of("Deals 50 damage every 3 seconds").slotsIn("3 saniyede bir 50 hasar verir");
        assertEquals("9 saniyede bir 75 hasar verir", NumberTemplate.of("Deals 75 damage every 9 seconds").fill(slotted));
    }

    /** Real Google replies: Turkish, French and Russian. */
    @ParameterizedTest
    @ValueSource(strings = {"§7Fiyat: §61.204,5 jeton", "§7Prix\u00a0: §61\u00a0204,5 pièces", "§7Цена: §61 204,5 монет."})
    void knowsPricesWrittenTheLocalWay(String translation) {
        String slotted = NumberTemplate.of("§7Price: §61,204.5 coins").slotsIn(translation);
        assertEquals(translation.replaceFirst("1[^§]204,5", "1,310"), NumberTemplate.of("§7Price: §61,310 coins").fill(slotted));
    }

    @Test
    void refusesWhenItCannotTellNumbersApart() {
        assertNull(NumberTemplate.of("5 of 5").slotsIn("5 / 5"));
        assertNull(NumberTemplate.of("3 to 50").slotsIn("3 ila 3"));
        assertNull(NumberTemplate.of("2.5M XP").slotsIn("250万XP"));
    }
}
