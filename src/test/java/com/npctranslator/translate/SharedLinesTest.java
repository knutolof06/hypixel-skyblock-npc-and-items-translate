package com.npctranslator.translate;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SharedLinesTest {

    private static SharedLines.Sheet sheet(String language, Map<String, String> lines, Map<String, String> terms) {
        SharedLines.Sheet sheet = new SharedLines.Sheet();
        sheet.language = language;
        sheet.lines = lines;
        sheet.terms = terms;
        return sheet;
    }

    @Test
    void otherJsonFilesAreRefused() {
        assertNull(SharedLines.check(null));
        assertNull(SharedLines.check(sheet(null, Map.of("a", "b"), null)));
        assertNull(SharedLines.check(sheet("../tr", Map.of("a", "b"), null)));
        assertNull(SharedLines.check(sheet("tr", null, null)));
        assertNull(SharedLines.check(sheet("tr", Map.of("12", "13"), Map.of())));
    }

    @Test
    void strangeLinesAreDropped() {
        Map<String, String> lines = new HashMap<>(Map.of("Hello", "Mer\nhaba", "Price \u00010\u0002", "Fiyat \u00010\u0002", "x".repeat(2000), "y", "Empty", " "));
        lines.put("Nothing", null);
        SharedLines.Sheet checked = SharedLines.check(sheet("tr", lines, Map.of("Bazaar", "")));
        assertEquals(Map.of("Hello", "Mer haba", "Price \u00010\u0002", "Fiyat \u00010\u0002"), checked.lines);
        assertEquals(Map.of("Bazaar", ""), checked.terms);
    }

    @Test
    void aDialectStillUsesSharedLines() {
        SharedLines.lines = Map.of("tr", Map.of("Hello", "Merhaba"));
        assertEquals("Merhaba", SharedLines.get("tr~STREET", "Hello"));
        assertNull(SharedLines.get("de", "Hello"));
        SharedLines.lines = Map.of();
    }

    @Test
    void thereIsALimit() {
        Map<String, String> terms = new HashMap<>();
        for (int i = 0; i < 1000; i++) terms.put("term " + i, "t");
        assertEquals(300, SharedLines.check(sheet("tr", null, terms)).terms.size());
    }
}
