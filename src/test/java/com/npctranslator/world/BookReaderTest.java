package com.npctranslator.world;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookReaderTest {

    @Test
    void aSentenceOverTwoPagesIsPutTogether() {
        assertEquals(List.of("Once upon a time there was a miner.", "He dug deep", "\f", "The end."),
                BookReader.paragraphs(List.of("Once upon a time there was", "a miner.\nHe dug deep\n", "The end.")));
    }

    @Test
    void aColourGoesOnInTheNextLine() {
        assertEquals(List.of("§cRed", "§cstill red"), BookReader.paragraphs(List.of("§cRed\nstill red")));
    }

    @Test
    void gapsStayEmpty() {
        assertEquals(List.of("§lTitle", "", "", "§lText"), BookReader.paragraphs(List.of("§lTitle\n\n§r§l \nText")).stream().map(line -> line.replace("§r", "")).toList());
    }

    /** Every line used to double the codes of the next one. */
    @Test
    void manyCodesDoNotPileUp() {
        List<String> lines = BookReader.paragraphs(List.of("§lx§o\n".repeat(200)));
        assertEquals("§l§o§lx§o", lines.get(199));
    }

    @Test
    void emptyPagesSurvive() {
        assertEquals(List.of("One", "\f", "", "\f", "Two"), BookReader.paragraphs(List.of("One", "", "Two")));
    }
}
