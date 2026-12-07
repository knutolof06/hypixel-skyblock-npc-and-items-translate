package com.npctranslator.chat;

import com.npctranslator.chat.WordBook.Word;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WordBookTest {

    private static Word word(String meaning, int known) {
        Word word = new Word();
        word.meaning = meaning;
        word.known = known;
        return word;
    }

    @Test
    void findsTheWordBetweenTheMarks() {
        assertEquals("traveler", WordBook.bare("(traveler!\""));
        assertEquals("don't", WordBook.bare("don't,"));
        assertEquals("", WordBook.bare("+50%"));
    }

    @Test
    void asksFourDifferentMeanings() {
        List<Word> words = new ArrayList<>(List.of(word("köy", 2), word("kılıç", 2), word("elma", 0), word("yol", 2), word("yol", 2)));
        for (int seed = 0; seed < 50; seed++) {
            WordBook.Question question = WordBook.question(words, null, new Random(seed));
            assertEquals("elma", question.word().meaning, "the least known word comes first");
            assertEquals(4, new HashSet<>(question.meanings()).size());
            assertTrue(question.meanings().contains("elma"));
            assertNotEquals("elma", WordBook.question(words, words.get(2), new Random(seed)).word().meaning, "but not twice in a row");
        }
    }

    @Test
    void needsFourMeanings() {
        assertNull(WordBook.question(List.of(word("a", 0), word("b", 0), word("c", 0), word("c", 0)), null, new Random(1)));
    }
}
