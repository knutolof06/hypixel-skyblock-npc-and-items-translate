package com.npctranslator.text;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SentencesTest {

    private static List<String> joined(int shortest, String... lines) {
        return Sentences.group(List.of(lines), shortest).stream().map(Sentences::join).toList();
    }

    @Test
    void aBrokenSentenceIsPutTogether() {
        assertEquals(List.of("§7Damage: §c+100", "", "§6Ability: Instant Transmission", "§7Teleport §a8 blocks §7ahead of you and gain §a+50 §fSpeed §7for §a3 seconds§7.", "", "§9§lRARE SWORD"),
                joined(Sentences.TOOLTIP, "§7Damage: §c+100", "", "§6Ability: Instant Transmission", "§7Teleport §a8 blocks §7ahead of", "§7you and gain §a+50 §fSpeed §7for", "§a3 seconds§7.", "", "§9§lRARE SWORD"));
    }

    @Test
    void listsStayLists() {
        String[] stats = {"§7Strength: §c+50", "§7Crit Chance: §c+10%", "§7Crit Damage: §c+100%"};
        assertEquals(List.of(stats), joined(Sentences.TOOLTIP, stats));
        String[] names = {"Enchanted Diamond Block", "Enchanted Gold Block", "Enchanted Iron Block"};
        assertEquals(List.of(names), joined(Sentences.TOOLTIP, names));
    }

    @Test
    void signsHaveShorterLines() {
        assertEquals(List.of("Welcome to the village!", "Have fun"), joined(Sentences.SIGN, "Welcome to the", "village!", "Have fun"));
    }

    @Test
    void knowsTheColourAtTheEnd() {
        assertEquals("§c§l", Sentences.active("§aHello §cthere §lyou"));
        assertEquals("§r", Sentences.active("§l§cHello§r"));
    }
}
